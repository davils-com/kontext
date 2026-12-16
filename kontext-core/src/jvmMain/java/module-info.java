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

@SuppressWarnings({"module", "requires-automatic", "requires-transitive-automatic"})
module com.davils.kontext.core {
    requires transitive kotlin.stdlib;
    requires transitive com.davils.kore.core;
    requires transitive com.davils.kore.kheck;
    requires transitive com.davils.konfetti.core;
    requires transitive com.davils.kollect.core;
    requires transitive com.davils.kontinuity.retry;
    requires com.davils.konnect.core;
    requires com.davils.konnect.internetprotocol;
    requires transitive com.davils.knot.shutdown;
    requires transitive com.davils.knot.failure;
    requires transitive kotlinx.coroutines.core;

    exports com.davils.kontext.core;
    exports com.davils.kontext.core.component;
    exports com.davils.kontext.core.container;
    exports com.davils.kontext.core.definition;
    exports com.davils.kontext.core.error;
    exports com.davils.kontext.core.extension;
    exports com.davils.kontext.core.failure;
    exports com.davils.kontext.core.holder;
    exports com.davils.kontext.core.java;
    exports com.davils.kontext.core.observe;
    exports com.davils.kontext.core.parameter;
    exports com.davils.kontext.core.property;
    exports com.davils.kontext.core.shutdown;
    exports com.davils.kontext.core.verify;
}
