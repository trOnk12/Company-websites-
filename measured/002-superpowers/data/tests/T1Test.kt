import kotlin.test.*

class T1Test {
    private fun lt(a: String, b: String) {
        assertTrue(compareVersions(a, b) < 0, "$a < $b")
        assertTrue(compareVersions(b, a) > 0, "$b > $a")
    }
    private fun eq(a: String, b: String) = assertEquals(0, compareVersions(a, b), "$a == $b")
    private fun bad(v: String) {
        assertFailsWith<IllegalArgumentException>("invalid: '$v'") { compareVersions(v, "1.0.0") }
        assertFailsWith<IllegalArgumentException>("invalid: '$v'") { compareVersions("1.0.0", v) }
    }

    @Test fun coreNumbersAreNumeric() { lt("1.0.0", "2.0.0"); lt("2.0.0", "2.1.0"); lt("2.1.0", "2.1.1"); lt("1.9.0", "1.10.0"); eq("1.2.3", "1.2.3") }
    @Test fun specPrereleaseChain() {
        val chain = listOf("1.0.0-alpha", "1.0.0-alpha.1", "1.0.0-alpha.beta", "1.0.0-beta", "1.0.0-beta.2", "1.0.0-beta.11", "1.0.0-rc.1", "1.0.0")
        for (i in chain.indices) for (j in i + 1 until chain.size) lt(chain[i], chain[j])
    }
    @Test fun prereleaseLowerThanRelease() = lt("1.0.0-rc.1", "1.0.0")
    @Test fun numericIdentifierLowerThanAlphanumeric() = lt("1.0.0-1", "1.0.0-a")
    @Test fun alphanumericComparedInAscii() { lt("1.0.0-Beta", "1.0.0-alpha"); lt("1.0.0-a.b", "1.0.0-a-b") }
    @Test fun longerPrereleaseWinsWhenPrefixEqual() = lt("1.0.0-alpha.1", "1.0.0-alpha.1.0")
    @Test fun buildMetadataIgnored() { eq("1.0.0+build.1", "1.0.0+build.2"); eq("1.0.0-rc.1+x", "1.0.0-rc.1"); lt("1.0.0-rc.1+zzz", "1.0.0+aaa") }
    @Test fun hyphensAllowedInIdentifiers() { eq("1.0.0-x-y-z.--", "1.0.0-x-y-z.--"); lt("1.0.0--", "1.0.0-a") }
    @Test fun hugeNumbers() { lt("18446744073709551615.0.0", "18446744073709551616.0.0"); lt("1.0.0-rc.9", "1.0.0-rc.10000000000000000000") }
    @Test fun rejectsMissingParts() { bad("1"); bad("1.0"); bad("1.0.0.0"); bad("") }
    @Test fun rejectsLeadingZeros() { bad("01.0.0"); bad("1.00.0"); bad("1.0.0-01") }
    @Test fun allowsZeroAndLeadingZeroAlphanumeric() { eq("0.0.0", "0.0.0"); lt("1.0.0-0", "1.0.0-0a"); eq("1.0.0+001", "1.0.0+002") }
    @Test fun rejectsEmptyIdentifiers() { bad("1.0.0-"); bad("1.0.0+"); bad("1.0.0-alpha..1"); bad("1.0.0-alpha."); bad("1.0.0+a..b") }
    @Test fun rejectsBadCharactersAndPrefixes() { bad("v1.0.0"); bad("1.0.0-al_pha"); bad(" 1.0.0"); bad("1.0.0 "); bad("1.0.0-ä"); bad("-1.0.0"); bad("1.0.0\n") }
}
