package com.morizero.h2cs

import com.morizero.h2cs.H2CSVisitorExtension.writeCSharpBinding
import com.morizero.h2cs.H2CSVisitorExtension.writeFrameworkBinding
import com.morizero.h2cs.api.toCS
import com.morizero.h2cs.api.toFrameworkBinding
import com.morizero.h2cs.model.APIInfo
import com.morizero.h2cs.model.SimpleContext
import org.antlr.v4.runtime.CharStreams
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class BindingOutputTest {
    private val ctx = SimpleContext("Demo").apply {
        inputCodePointCharStream = CharStreams.fromString("")
        typeMapping = typeMapping + (listOf("Count") to "int")
    }
    private val visitor = H2CSVisitor(ctx).apply {
        apiList.add(APIInfo().apply {
            functionName = "DemoSize"
            returnType.type = listOf("Count")
            frameworkDeclarationRest = "()"
        })
    }

    @Test
    fun templatesCanDecorateTheDefaults(@TempDir dir: File) {
        val cs = dir.resolve("managed/BindingC.cs")
        val cpp = dir.resolve("native/FrameworkBinding.cpp")
        visitor.writeCSharpBinding(ctx, cs)
        visitor.writeFrameworkBinding(ctx, cpp)
        val originalCs = cs.readText()
        val originalCpp = cpp.readText()
        assertTrue(originalCs.startsWith("using System;\n"))
        assertTrue(originalCs.contains("public class BindingC"))
        assertTrue(originalCpp.startsWith("#include "))

        repeat(2) {
            visitor.writeCSharpBinding(ctx, cs) { context, functions, out ->
                out.write("// Generated\n")
                BindingTemplates.writeCSharp(context, functions, out, internalBinding = true)
            }
            assertEquals("// Generated\n" + originalCs.replace("public class", "internal class"), cs.readText())
            visitor.writeFrameworkBinding(ctx, cpp) { context, functions, out ->
                out.write("// Bridge\n")
                BindingTemplates.writeFramework(context, functions, out)
            }
            assertEquals("// Bridge\n$originalCpp", cpp.readText())
        }
    }

    @Test
    fun templateCanOwnTheEntireFile(@TempDir dir: File) {
        val cs = dir.resolve("BindingC.cs")
        visitor.writeCSharpBinding(ctx, cs) { context, functions, out ->
            assertEquals("int", context.resolveCPPTypeToCSType("Count"))
            out.write(functions.single().toCS(context))
        }
        assertTrue(cs.readText().contains("int Size()"))
        val cpp = dir.resolve("Bridge.cpp")
        visitor.writeFrameworkBinding(ctx, cpp) { _, functions, out ->
            out.write(functions.single().toFrameworkBinding())
        }
        assertTrue(cpp.readText().contains("return DemoSize();"))
    }

    @Test
    fun failedTemplateKeepsPreviousFile(@TempDir dir: File) {
        val cs = dir.resolve("BindingC.cs")
        cs.writeText("previous")
        assertThrows(IllegalStateException::class.java) {
            visitor.writeCSharpBinding(ctx, cs) { _, _, out ->
                out.write("unfinished")
                error("missing mapping")
            }
        }
        assertEquals("previous", cs.readText())
    }
}
