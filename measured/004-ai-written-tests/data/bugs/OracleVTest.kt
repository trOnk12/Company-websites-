import io.github.z4kn4fein.semver.*
import kotlin.test.*
class OracleVTest {
    private fun v(s: String) = s.toVersion()
    @Test fun v1() = assertTrue(v("1.0.0-1") < v("1.0.0-alpha"))
    @Test fun v2() = assertTrue(v("1.0.0-alpha") < v("1.0.0-alpha.1"))
    @Test fun v3() { assertFailsWith<VersionFormatException> { Version(1, 0, 0, preRelease = "01") } }
    @Test fun v4() = assertEquals("1.0.0-alpha.1.3", v("1.0.0-alpha.1.2").nextPreRelease().toString())
    @Test fun v5() = assertTrue(v("1.0.0-alpha") < v("1.0.0"))
    @Test fun v6() = assertEquals("1.2.4-beta", v("1.2.3-alpha").nextPatch("beta").toString())
    @Test fun v7() = assertEquals("1.3.0", v("1.2.3").nextMinor().toString())
    @Test fun v8() = assertEquals("1.0.0-alpha.2", v("1.0.0-alpha.1").nextPreRelease("alpha").toString())
}
