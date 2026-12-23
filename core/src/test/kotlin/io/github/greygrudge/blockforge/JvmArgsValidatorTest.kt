package io.github.greygrudge.blockforge

import io.github.greygrudge.blockforge.util.JvmArgsValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JvmArgsValidatorTest {

    @Test
    fun acceptsBlankAndCanonicalAikarFlags() {
        assertTrue(JvmArgsValidator.validate("").getOrThrow().isEmpty())
        assertTrue(JvmArgsValidator.validate("   ").getOrThrow().isEmpty())

        val aikarResult = JvmArgsValidator.validate(JvmArgsValidator.AIKAR_FLAGS)
        assertTrue("Expected canonical AIKAR_FLAGS to pass validation", aikarResult.isSuccess)
        assertTrue(aikarResult.getOrThrow().contains("-XX:+UseG1GC"))
    }

    @Test
    fun acceptsSafeHeapGcAndPropertyFlags() {
        val result = JvmArgsValidator.validate("-XX:+UseZGC -XX:+ZGenerational -Dsome.flag=true -Dmax.rate=10")
        assertTrue(result.isSuccess)
        assertEquals(listOf("-XX:+UseZGC", "-XX:+ZGenerational", "-Dsome.flag=true", "-Dmax.rate=10"), result.getOrThrow())
    }

    @Test
    fun rejectsDangerousFlagsAndPrefixVariants() {
        val dangerous = listOf(
            "-javaagent:/tmp/evil.jar",
            "-javaagent=/tmp/evil.jar",
            "-agentlib:jdwp=transport=dt_socket",
            "-agentpath:/tmp/evil.so",
            "-XX:OnOutOfMemoryError=sh",
            "-XX:OnError=id",
            "-XX:ErrorFile=/tmp/err.log",
            "-XX:HeapDumpPath=/tmp/dump.hprof",
            "-XX:StartFlightRecording=filename=/tmp/rec.jfr",
            "-Xbootclasspath/a:/tmp/evil.jar",
            "-Xbootclasspath:/tmp/evil.jar",
            "-cp=/tmp",
            "-classpath:/tmp",
            "--class-path=/tmp",
            "-jar",
            "--module-path=/tmp",
            "-p"
        )
        for (flag in dangerous) {
            val res = JvmArgsValidator.validate(flag)
            assertTrue("Expected '$flag' to be rejected", res.isFailure)
        }
    }

    @Test
    fun rejectsArgfilesShellMetacharactersAndNewlines() {
        val badInputs = listOf(
            "@/tmp/args.txt",
            "-XX:+UseG1GC;id",
            "-XX:+UseG1GC && whoami",
            "-Dfoo=`id`",
            "-Dfoo=\$(id)",
            "-Dfoo=bar\n-javaagent:/evil.jar",
            "-Dfoo=bar\r-Dbar=1",
            "-Dfoo=\"quoted\"",
            "-Dfoo='quoted'",
            "-Dfoo=bar|cat",
            "-Dfoo=bar>out",
            "-Dfoo=bar<in",
            "-Dfoo=bar\\baz",
            "positionalArg"
        )
        for (input in badInputs) {
            val res = JvmArgsValidator.validate(input)
            assertTrue("Expected '$input' to be rejected", res.isFailure)
        }
    }
}
