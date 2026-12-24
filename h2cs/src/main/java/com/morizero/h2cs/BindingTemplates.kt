package com.morizero.h2cs

import com.morizero.h2cs.api.toCS
import com.morizero.h2cs.api.toFrameworkBinding
import com.morizero.h2cs.model.APIInfo
import com.morizero.h2cs.model.Context
import java.io.Writer

/** A file renderer. The caller owns the writer and closes it after the callback returns. */
typealias BindingTemplate = (Context, List<APIInfo>, Writer) -> Unit

object BindingTemplates {
    fun writeCSharp(ctx: Context, functions: List<APIInfo>, out: Writer, internalBinding: Boolean = false) {
        val visibility = if (internalBinding) "internal" else "public"
        val result = """using System;
using System.Runtime.InteropServices;

namespace ${ctx.projectName}.Binding
{
    $visibility class BindingC
    {
#if UNITY_IOS && !UNITY_EDITOR
        private const string dllName = "__Internal";
        private const string EntryPointPrefix = "FrameworkBinding";
#else
        private const string dllName = "lib${ctx.projectName}";
        private const string EntryPointPrefix = "";
#endif

${functions.joinToString("\n\n") { it.toCS(ctx) }}

    }
}
"""

        out.write(result)
    }

    fun writeFramework(ctx: Context, functions: List<APIInfo>, out: Writer) {
        val result = """#include "${ctx.projectName}/${ctx.projectName.lowercase()}_game_interface.h"

extern "C" {

#ifdef __clang__
#pragma clang diagnostic push
#pragma clang diagnostic ignored "-Wunknown-attributes"
#endif

${functions.map { it.toFrameworkBinding() }.filter { it.isNotEmpty() }.joinToString("\n\n")}

#ifdef __clang__
#pragma clang diagnostic pop
#endif

}
"""

        out.write(result)
    }
}
