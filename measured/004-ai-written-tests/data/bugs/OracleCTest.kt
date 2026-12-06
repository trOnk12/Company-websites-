import io.github.z4kn4fein.semver.*
import io.github.z4kn4fein.semver.constraints.*
import kotlin.test.*
class OracleCTest {
    private fun ok(c: String, s: String) = s.toVersion() satisfies c.toConstraint()
    @Test fun c1() = assertTrue(ok("=>1.2.3", "1.2.3"))
    @Test fun c2() = assertFalse(ok("1.2.x", "1.3.0"))
    @Test fun c3() = assertTrue(ok("<=1.2.x", "1.2.5"))
    @Test fun c4() = assertTrue(ok("<=1.2.3", "1.2.3"))
    @Test fun c5() = assertFalse(ok(">=1.0.0 <2.0.0", "3.0.0"))
    @Test fun c6() = assertTrue(ok("1.X", "1.5.0"))
    @Test fun c7() = assertFalse(ok("^0.2.3", "0.3.0"))
    @Test fun c8() = assertFalse(ok("~1.2.3", "1.3.0"))
}
