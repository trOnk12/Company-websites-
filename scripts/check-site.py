"""Verify published file links, fragments, lesson exports and browser exercise routes."""
import json
import re
import xml.etree.ElementTree as ET
from collections import Counter
from html.parser import HTMLParser
from pathlib import Path
from urllib.parse import unquote, urljoin, urlsplit
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
ORIGIN = "https://pachulski.dev/"


class Page(HTMLParser):
    def __init__(self, path):
        super().__init__()
        self.ids = Counter()
        self.links = []
        self.canonicals = []
        self.in_head = self.noindex = self.refresh = False
        self.feed(path.read_text())
        self.close()

    def handle_endtag(self, tag):
        if tag == "head":
            self.in_head = False

    def handle_starttag(self, tag, attrs):
        values = dict(attrs)
        if tag == "head":
            self.in_head = True
        if tag == "link" and "canonical" in values.get("rel", "").lower().split():
            self.canonicals.append(values.get("href") if self.in_head else None)
        if tag == "meta":
            if values.get("name", "").lower() in ("robots", "googlebot"):
                self.noindex |= bool(re.search(r"\b(noindex|none)\b", values.get("content", ""), re.I))
            self.refresh |= values.get("http-equiv", "").lower() == "refresh"
        if values.get("id"):
            self.ids[values["id"]] += 1
        attr = {"a": "href", "script": "src", "img": "src", "link": "href"}.get(tag)
        if attr and values.get(attr) and "canonical" != values.get("rel"):
            self.links.append(values[attr])


def public_url(path):
    if path.endswith("/index.html") or path == "index.html":
        return ORIGIN + path[:-len("index.html")]
    if path.startswith(("course/", "learning/")):
        return ORIGIN + path[:-len(".html")]
    return ORIGIN + path


def check_sitemap(pages, errors):
    # Only hand-authored and generated site pages. Keep raw experiment data,
    # Markdown rendered by Pages, build templates and verification files separate.
    excluded = {
        "automatyzacja/case-study/index.html", "automatyzacja/case-study/warsztat/index.html",
        "korepetycje/olx/index.html", "korepetycje/udostepnij/index.html", "visits/index.html",
    }
    expected = set()
    for path, page in pages.items():
        url = public_url(path)
        if page.noindex != (path in excluded):
            errors.append(f"{path}: unexpected or missing noindex")
        if path in excluded:
            continue
        if page.canonicals != [url] or page.refresh:
            errors.append(f"{path}: expected one head canonical {url} and no refresh")
        expected.add(url)
    ns = "{http://www.sitemaps.org/schemas/sitemap/0.9}"
    tree = ET.parse(ROOT / "sitemap.xml").getroot()
    if tree.tag != ns + "urlset":
        errors.append("Invalid sitemap root or namespace")
    entries = []
    for item in tree.findall(ns + "url"):
        loc = item.findall(ns + "loc")
        if len(loc) != 1 or not loc[0].text:
            errors.append("Expected one non-empty loc per sitemap entry")
        else:
            entries.append(loc[0].text)
    for url, count in Counter(entries).items():
        if count != 1 or url not in expected:
            errors.append(f"Unexpected or repeated sitemap URL: {url}")
    for url in sorted(expected.difference(entries)):
        errors.append(f"Missing sitemap URL: {url}")
    if "Sitemap: " + ORIGIN + "sitemap.xml" not in (ROOT / "robots.txt").read_text().splitlines():
        errors.append("Missing sitemap reference in robots.txt")


def run():
    paths = [ROOT / "index.html"]
    for directory in ("pl", "nl", "automatyzacja", "course", "measured", "design-system", "learning", "labs", "korepetycje", "visits"):
        paths.extend((ROOT / directory).rglob("*.html"))
    pages = {path.relative_to(ROOT).as_posix(): Page(path) for path in paths}
    errors = []
    # These are coordination documents, not binary assets. A valid Pages build
    # cannot prove their contents survived an upload with the correct encoding.
    documents = {
        "AGREEMENTS.md": "# Agreements with Mateusz",
        "HANDOFF.md": "# Claude",
        "SPRINTS.md": "# Sprints:",
        "_course/COVERAGE.md": "# What can a learner",
        "_course/HANDOFF.md": "# Course engineering handoff",
        "_course/PROFESSIONAL-SKILLS.md": "# Verifiable engineering skills map",
    }
    for path, heading in documents.items():
        try:
            text = (ROOT / path).read_text(encoding="utf-8")
            if not text.startswith(heading) or "\x00" in text or "\ufffd" in text:
                errors.append(f"{path}: invalid coordination document")
        except (OSError, UnicodeError) as exc:
            errors.append(f"{path}: not readable as UTF-8: {exc}")
    check_sitemap(pages, errors)
    topics = 0
    for folder in sorted((ROOT / "_course").iterdir()):
        source = folder / "course.json"
        if not source.exists():
            continue
        config = json.loads(source.read_text())
        roadmap = folder / "ROADMAP.md"
        try:
            text = roadmap.read_text(encoding="utf-8")
            if not text.startswith("# ") or "\x00" in text or "\ufffd" in text:
                errors.append(f"{folder.name}: invalid roadmap")
            for link in re.findall(r"\]\(([^)]+)\)", text):
                url = urlsplit(link)
                if url.scheme or url.netloc or not url.path or url.path.startswith("/"):
                    continue
                if not (folder / unquote(url.path)).exists():
                    errors.append(f"{folder.name}: missing roadmap target {link}")
        except (OSError, UnicodeError) as exc:
            errors.append(f"{folder.name}: missing or unreadable roadmap: {exc}")
        target = ROOT / "course" / folder.name
        with ZipFile(target / (folder.name + "-obsidian.zip")) as archive:
            if archive.testzip():
                errors.append(f"{folder.name}: damaged offline archive")
            notes = [archive.read(name).decode() for name in archive.namelist() if name.endswith(".md")]
            text = "\n".join(notes)
            for module in config["modules"]:
                for lesson in module["puzzles"]:
                    slug = Path(lesson).stem
                    if not (target / (slug + ".html")).is_file():
                        errors.append(f"{folder.name}: missing puzzle {slug}")
                    else:
                        html = (target / (slug + ".html")).read_text()
                        if "mailto:" in html or 'href="../../#contact">Contact me</a>' not in html:
                            errors.append(f"{folder.name}: use the shared contact page in {slug}")
            topics_file = folder / "topics.json"  # optional, as in build-course.js
            for chapter in (json.loads(topics_file.read_text()) if topics_file.is_file() else []):
                for lesson in chapter["lessons"]:
                    topics += 1
                    if lesson.get("kotlin") and "```kotlin\n" + lesson["kotlin"] + "\n```" not in text:
                        errors.append(f"{folder.name}: missing Kotlin in offline copy of {lesson['title']}")
                    if lesson.get("sql") and "```sql\n" + lesson["sql"] + "\n```" not in text:
                        errors.append(f"{folder.name}: missing SQL in offline copy of {lesson['title']}")
                    if lesson["source"] not in text or lesson["answer"] not in text:
                        errors.append(f"{folder.name}: incomplete export of {lesson['title']}")

    workbenches = {"labs/backend-workbench/index.html": "backend-ops", "labs/jvm-workbench/index.html": "jvm"}
    for path, page in pages.items():
        for name, count in page.ids.items():
            if count > 1:
                errors.append(f"{path}: duplicate id {name}")
        for href in page.links:
            url = urlsplit(urljoin(public_url(path), href))
            if url.hostname != "pachulski.dev":
                continue
            dest = unquote(url.path).lstrip("/")
            if not dest or dest.endswith("/"):
                dest += "index.html"
            if dest.startswith(("course/", "learning/")) and dest + ".html" in pages:
                dest += ".html"
            elif dest.startswith(("course/", "learning/")) and url.path.endswith(".html"):
                errors.append(f"{path}: noncanonical link {href}")
            if not (ROOT / dest).is_file():
                errors.append(f"{path}: missing file {href}")
            elif url.fragment and dest in pages and unquote(url.fragment) not in pages[dest].ids:
                course = workbenches.get(dest)
                if course and url.fragment in {p.stem for p in (ROOT / "_course" / course).glob("[0-9]*.md")}:
                    continue  # These fragments select the experiment in the browser.
                errors.append(f"{path}: missing target {href}")
    if errors:
        raise SystemExit("\n".join(errors))
    print(f"Verified internal links on {len(pages)} pages and {topics} exported practice topics.")


if __name__ == "__main__":
    run()
