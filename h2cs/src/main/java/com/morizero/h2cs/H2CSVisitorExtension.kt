package com.morizero.h2cs

import com.morizero.h2cs.model.Context
import java.io.File
import java.io.StringWriter

object H2CSVisitorExtension {
    @JvmOverloads
    fun H2CSVisitor.writeCSharpBinding(
        ctx: Context,
        outFile: File,
        template: BindingTemplate = BindingTemplates::writeCSharp,
    ) = writeBinding(ctx, outFile, template)

    @JvmOverloads
    fun H2CSVisitor.writeFrameworkBinding(
        ctx: Context,
        outFile: File,
        template: BindingTemplate = BindingTemplates::writeFramework,
    ) = writeBinding(ctx, outFile, template)

    private fun H2CSVisitor.writeBinding(ctx: Context, outFile: File, template: BindingTemplate) {
        // Finish rendering before replacing a previously generated file.
        val content = StringWriter().use { writer ->
            template(ctx, apiList.toList(), writer)
            writer.toString()
        }
        outFile.parentFile?.mkdirs()
        outFile.writeText(content)
    }
}
