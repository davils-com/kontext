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
@file:OptIn(ExperimentalForeignApi::class)

package com.davils.kontext.core.internal

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.free
import kotlinx.cinterop.nativeHeap
import kotlinx.cinterop.ptr
import platform.posix.pthread_cond_broadcast
import platform.posix.pthread_cond_destroy
import platform.posix.pthread_cond_init
import platform.posix.pthread_cond_t
import platform.posix.pthread_cond_wait
import platform.posix.pthread_mutex_destroy
import platform.posix.pthread_mutex_init
import platform.posix.pthread_mutex_lock
import platform.posix.pthread_mutex_t
import platform.posix.pthread_mutex_unlock

internal actual fun platformMonitor(): Monitor {
    val mutex = nativeHeap.alloc<pthread_mutex_t>()
    val changed = nativeHeap.alloc<pthread_cond_t>()
    check(pthread_mutex_init(mutex.ptr, null) == 0) { MONITOR_REFUSED }
    check(pthread_cond_init(changed.ptr, null) == 0) { MONITOR_REFUSED }
    return object : Monitor {
        override fun lock() {
            pthread_mutex_lock(mutex.ptr)
        }

        override fun unlock() {
            pthread_mutex_unlock(mutex.ptr)
        }

        override fun await() {
            pthread_cond_wait(changed.ptr, mutex.ptr)
        }

        override fun signalAll() {
            pthread_cond_broadcast(changed.ptr)
        }

        override fun release() {
            pthread_cond_destroy(changed.ptr)
            pthread_mutex_destroy(mutex.ptr)
            nativeHeap.free(changed)
            nativeHeap.free(mutex)
        }
    }
}
