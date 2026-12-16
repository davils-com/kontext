/*
 * Copyright 2026 Davils
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.davils.kontext.core.internal

import kotlin.native.concurrent.ThreadLocal

@ThreadLocal
private val enteredOnThisThread: MutableSet<Reentry> = mutableSetOf()

internal actual fun platformReentry(): Reentry = object : Reentry {
    override fun <T : Any> outermost(block: () -> T): T? {
        val isOutermost = enteredOnThisThread.add(this)
        if (!isOutermost) return null
        try {
            return block()
        } finally {
            enteredOnThisThread.remove(this)
        }
    }
}
