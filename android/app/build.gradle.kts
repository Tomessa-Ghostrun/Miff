import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

// LOC-2a. -Pmiff.locationBlocking=false relaxes the blocking of the location screen (see defaultConfig). That is a TEST option: a RELEASE
// build (release, releaseLike) refuses it unless -Pmiff.allowRelaxedLocationInRelease=true is ALSO given, on purpose (a decision of the PM, for
// instance if a store refuses the blocking). The default is "true" everywhere. Checked by PermissionPrivacyTest.
val locationBlockingProperty: String = providers.gradleProperty("miff.locationBlocking").getOrElse("true")

// REVIEW WINDOW (ticket docs/tickets/pop-ins-avis.md, decision of the PM of 2026-11-07: built as drawn, risk assumed). BuildConfig.REVIEW_PROMPT is true in the debug build
// (internal tests) and FALSE in release and releaseLike: the window is ABSENT from every build that can be distributed. -Pmiff.reviewPrompt=true|false forces it either
// way for a TEST; a RELEASE build (release, releaseLike) refuses "true" unless -Pmiff.allowReviewPromptInRelease=true is ALSO given, on purpose: only after the PM has
// reconfirmed the window at the gate "prêt à soumettre". Checked by ReviewPromptReleaseTest, and on the real bundle by android.yml.
val reviewPromptProperty: String? = providers.gradleProperty("miff.reviewPrompt").orNull

// ALERTE « Je suis en danger » (ticket docs/tickets/alerte-danger.md, decision of the PM of 2026-11-18). BuildConfig.ALERT_DANGER is the SWITCH of the whole function (the gesture of
// 5 seconds, the banner, the red card, the listener of the alerts, the deletion of the alert in the lots of stop of sharing / leaving / removal / deletion of a Miff, the push
// "circle_alert"). It is TRUE in the debug build (internal tests) and FALSE in release and releaseLike: the function is ABSENT from every build that can be distributed until
// the rules (backend/firestore.rules, point 16) AND the function notifierAlerte are deployed by the PM. -Pmiff.alertDanger=true|false forces it either way for a TEST; a RELEASE
// build (release, releaseLike) refuses "true" unless -Pmiff.allowAlertDangerInRelease=true is ALSO given, on purpose, once the PM has deployed the backend. Checked by AlertDangerFlagTest.
val alertDangerProperty: String? = providers.gradleProperty("miff.alertDanger").orNull

// CENTRE DE NOTIFICATIONS COMPLET (ticket docs/tickets/centre-notifications-complet.md, CNC-A, decision of the PM of 2026-11-19). BuildConfig.NOTIF_JOURNAL is the SWITCH of the READING of the
// journal of the server (`users/{uid}/notifications`, written by the functions notifierUpdate and notifierAlerte): the request from a cursor at the foreground, at the opening of the centre and at the
// arrival of a push, and the deletion of an entry with its line. It is TRUE in the debug build (internal tests) and FALSE in release and releaseLike: until the rules (backend/firestore.rules) and the
// functions are deployed by the PM, a distributed build reads nothing there (a reading refused by the rules would still be paid). The lines written by the app itself (pushes, reminders) do not depend
// on it. -Pmiff.notifJournal=true|false forces it either way for a TEST; a RELEASE build (release, releaseLike) refuses "true" unless -Pmiff.allowNotifJournalInRelease=true is ALSO given, on purpose,
// once the PM has deployed the backend. Checked by NotifJournalGuardTest.
val notifJournalProperty: String? = providers.gradleProperty("miff.notifJournal").orNull

// MIFF+ PURCHASE (ticket docs/tickets/premium-achat-reel.md, SRV-8A, decision of the PM of 2026-11-21). BuildConfig.PREMIUM_PURCHASE is the SWITCH of the real purchase: the offer
// with prices and buttons, the call to the Google Play Billing Library, the two functions of the server (preparerAchat, synchroniserAchat), the Abonnement screen of the Settings with
// its states, the purge of the billing data at the deletion of the account (the reminder to cancel in the store was dropped: no such reminder exists). It is TRUE in the debug build (internal tests) and FALSE in release and releaseLike: until the five functions of billing
// are deployed by the PM AND the products exist in the Play Console, a distributed build shows the offer as "Miff+ arrive bientôt" with no price and no button, exactly as before.
// -Pmiff.premiumPurchase=true|false forces it either way for a TEST; a RELEASE build (release, releaseLike) refuses "true" unless -Pmiff.allowPremiumPurchaseInRelease=true is ALSO
// given, on purpose (the release workflow gives both when the PM chooses "premium_purchase = true", docs/dev/premium-achat-android-test.md). Checked by PremiumPurchaseGuardTest.
val premiumPurchaseProperty: String? = providers.gradleProperty("miff.premiumPurchase").orNull

// END OF A MIFF+ SUBSCRIPTION (ticket docs/tickets/prem-fin-v2.md, PREM-FIN-A, decision of the PM of 2026-12-03). BuildConfig.PREM_FIN is the SWITCH of the whole function on the phone: the reading of
// the end of the subscription (entitlements, memberships, Miffs, places), the closable banner of the Feed and the Profile, the screen "Ce qui sera supprimé", and the wait of the periodic offer.
// It is TRUE in the debug build (internal tests) and FALSE in release and releaseLike: the server (function purgerExcedents, deployed with its switch billingConfig/options.purgeExcedents OFF)
// deletes nothing yet, so a distributed build says nothing about a deletion until the PM lights the flag. Order of the release: read the journal `excedent.bilan` without deleting, publish
// the app with PREM_FIN lit, wait at least 7 days of circulation, THEN the PM lights purgeExcedents (docs/release/README.md). -Pmiff.premFin=true|false forces it either way for a TEST; a RELEASE
// build (release, releaseLike) refuses "true" unless -Pmiff.allowPremFinInRelease=true is ALSO given, on purpose. Checked by PremFinFlagTest.
val premFinProperty: String? = providers.gradleProperty("miff.premFin").orNull

// FAKE STORE (debug only). BuildConfig.BILLING_FAKE = true in the debug build: the purchase is played by a FAKE store, a fake server and a fake entitlement (src/debug), so that the
// whole interface can be tried without the app being in the Play Console (no real product, no payment, nothing granted: the fake never writes anything). -Pmiff.billingFake=false makes the
// debug build talk to the REAL Google Play Billing Library (to test with a licence tester on an internal-track install). It is ALWAYS false in release and releaseLike: the fake is
// not even compiled there (src/release has its own factory) and the CI looks for its marker in the bundle.
val billingFakeProperty: String? = providers.gradleProperty("miff.billingFake").orNull

// PERIODIC OFFER (ticket docs/tickets/paywall-periodique.md, decision of the PM of 2026-11-25): it is ON in EVERY build, with NO switch. The one number is PeriodicPaywallDefaults.OPENINGS_BETWEEN (10).
// DEBUG BUILD ONLY: -Pmiff.periodicPaywallOpenings=N (1 to 9) LOWERS the threshold (to try the rule without opening the app 10 times; a value of 10 or more changes nothing). The release and
// releaseLike builds always get 0 ("no override") and ignore the property. Checked by PeriodicPaywallBuildTest.
val periodicPaywallOpeningsProperty: String? = providers.gradleProperty("miff.periodicPaywallOpenings").orNull

// VERSIONS (docs/release/checklist-android.md). Nothing is frozen here any more:
// - versionName = the first "## [x.y.z]" heading of android/CHANGELOG.md (one place: the changelog the team already keeps), or -Pmiff.versionName=... for a test.
// - versionCode = -Pmiff.versionCode=N when given (the release workflow gives its own run number: Google Play only accepts a code HIGHER than every one it has
//   already received, so a signed release MUST be given one on purpose, see the guard at the end of this file). Without it (local builds, test APKs of the CI,
//   unsigned bundle): derived from the version, major * 1 000 000 + minor * 1 000 + patch (0.32.0 -> 32000): always growing with the changelog, never 1.
// The file is read through a Gradle provider, so that the configuration cache notices when the changelog changes.
val changelogVersion: String =
    providers
        .fileContents(rootProject.layout.projectDirectory.file("CHANGELOG.md"))
        .asText
        .map { text ->
            Regex("""(?m)^## \[(\d+\.\d+\.\d+)]""").find(text)?.groupValues?.get(1)
                ?: throw GradleException(
                    "android/CHANGELOG.md has no heading like \"## [0.32.0]\": the versionName cannot be derived from it",
                )
        }.get()
// LANGUAGES REALLY PROVIDED (ticket I18N-4L): the languages of the registry whose texts exist in this build (res/values for English, res/values-xx/strings.xml for
// the others). Settings > Langue only offers these (a language declared in the registry but not yet translated would show English under its own name), and the
// language chosen in the app is only applied when it is one of them. Each file is read through a Gradle provider, so that the configuration cache notices when
// a language is added. The candidates are the languages of docs/contracts/i18n-languages.json (AppLanguageRegistryTest fails if the two differ).
val providedLanguages: String =
    listOf("de", "en", "es", "fr", "it", "pt")
        .filter { code ->
            val folder = if (code == "en") "values" else "values-$code"
            providers
                .fileContents(layout.projectDirectory.file("src/main/res/$folder/strings.xml"))
                .asBytes
                .isPresent
        }.joinToString(",")
val appVersionName: String = providers.gradleProperty("miff.versionName").getOrElse(changelogVersion)
require(Regex("""\d+\.\d+\.\d+(-[0-9A-Za-z.]+)?""").matches(appVersionName)) {
    "miff.versionName must look like 1.2.3 (optionally followed by -suffix)"
}
val explicitVersionCode: String? = providers.gradleProperty("miff.versionCode").orNull
val appVersionCode: Int =
    if (explicitVersionCode != null) {
        val parsed = explicitVersionCode.toIntOrNull()
        require(parsed != null && parsed in 1..2_100_000_000) {
            "miff.versionCode must be a whole number between 1 and 2100000000 (Google Play limit)"
        }
        parsed
    } else {
        val (major, minor, patch) = appVersionName.substringBefore('-').split('.').map { it.toInt() }
        require(major < 2000 && minor < 1000 && patch < 1000) {
            "the version $appVersionName is too large to derive a versionCode: give -Pmiff.versionCode"
        }
        major * 1_000_000 + minor * 1_000 + patch
    }

// UPLOAD KEY (Google Play). The signature of a release comes from ENVIRONMENT VARIABLES ONLY, set by the release workflow (.github/workflows/android-release.yml)
// after it has decoded the keystore from a GitHub secret into a temporary file of the runner. Nothing is read from a file of the repository, nothing is committed
// (the keystore, the passwords and the alias never appear in a Gradle file, a property file or a log). With NONE of the four variables the release stays UNSIGNED
// (what the CI builds on every pull request, what a developer builds locally). With only SOME of them the build FAILS: a half-configured signature must never turn
// into a silently unsigned bundle. The key is an UPLOAD key: with Play App Signing, Google re-signs what is sent with its own key, which Miff never holds.
val uploadSigningVariables =
    listOf("MIFF_UPLOAD_STORE_FILE", "MIFF_UPLOAD_STORE_PASSWORD", "MIFF_UPLOAD_KEY_ALIAS", "MIFF_UPLOAD_KEY_PASSWORD")
val uploadSigning: Map<String, String> =
    uploadSigningVariables
        .mapNotNull { name ->
            providers
                .environmentVariable(name)
                .orNull
                ?.takeIf { it.isNotBlank() }
                ?.let { name to it }
        }.toMap()
require(uploadSigning.isEmpty() || uploadSigning.size == uploadSigningVariables.size) {
    "The upload signature is half configured: set all of ${uploadSigningVariables.joinToString()} or none of them"
}
val uploadSigningConfigured: Boolean = uploadSigning.isNotEmpty()
require(!uploadSigningConfigured || file(uploadSigning.getValue("MIFF_UPLOAD_STORE_FILE")).isFile) {
    "MIFF_UPLOAD_STORE_FILE does not point to a file"
}

android {
    namespace = "com.tomessa.miff"
    // compileSdk 37 (not 36): the current AndroidX releases (Compose 1.12, Navigation 2.10, Core 1.19) require it.
    // compileSdk only unlocks APIs at build time; runtime behavior is set by targetSdk, kept at 36 (Google Play requirement).
    compileSdk = 37

    defaultConfig {
        applicationId = "com.tomessa.miff"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName

        // Single place for the public pages of the legal texts (AUTH-W, not deployed yet) and for the provisional
        // contact (ticket decision N2: replace by a dedicated address before the external beta).
        // Override without editing the code: -Pmiff.legalBaseUrl=... and -Pmiff.supportEmail=...
        // A "/" at the end is removed here too (the app also copes with it, see legalPageUrl).
        val legalBaseUrl =
            providers.gradleProperty("miff.legalBaseUrl").getOrElse("https://miff-3d283.web.app").trimEnd('/')
        val supportEmail = providers.gradleProperty("miff.supportEmail").getOrElse("tomessa.mfouka@gmail.com")
        require(legalBaseUrl.startsWith("https://")) { "miff.legalBaseUrl must be an https:// address (no clear text)" }
        buildConfigField("String", "LEGAL_BASE_URL", "\"$legalBaseUrl\"")
        buildConfigField("String", "SUPPORT_EMAIL", "\"$supportEmail\"")
        buildConfigField("String", "PROVIDED_LANGUAGES", "\"$providedLanguages\"")
        // LOC-1 (places). Providers of the map and of the address suggestions: all free, none needs a key (decision of the ticket,
        // section 12). Override without editing the code: -Pmiff.mapStyleUrl=..., -Pmiff.photonUrl=... (https only).
        // The optional fallback of the suggestions (Geoapify, free plan) is OFF unless a key is given at build time with
        // -Pmiff.geoapifyKey=... (in your own ~/.gradle/gradle.properties): NO key is ever committed. A key inside an app can be
        // extracted: turning the fallback on in a published build is a decision of the PM (see docs/dev/lieux-fournisseurs-gratuits.md).
        val mapStyleUrl =
            providers.gradleProperty("miff.mapStyleUrl").getOrElse("https://tiles.openfreemap.org/styles/positron")
        val photonUrl = providers.gradleProperty("miff.photonUrl").getOrElse("https://photon.komoot.io/api/")
        val geoapifyKey = providers.gradleProperty("miff.geoapifyKey").getOrElse("")
        require(mapStyleUrl.startsWith("https://")) { "miff.mapStyleUrl must be an https:// address (no clear text)" }
        require(photonUrl.startsWith("https://")) { "miff.photonUrl must be an https:// address (no clear text)" }
        require(Regex("[A-Za-z0-9]*").matches(geoapifyKey)) { "miff.geoapifyKey must only hold letters and digits" }
        buildConfigField("String", "PLACE_MAP_STYLE_URL", "\"$mapStyleUrl\"")
        buildConfigField("String", "PHOTON_URL", "\"$photonUrl\"")
        buildConfigField("String", "GEOAPIFY_KEY", "\"$geoapifyKey\"")
        // LOC-2a. Compile-time switch (AUT6, decision (e) of the PM): the location screen "Toujours autoriser" is BLOCKING by default, because
        // Miff only works with the precise location all the time. -Pmiff.locationBlocking=false relaxes it (a "Plus tard" link appears) in
        // case a store refuses the blocking (Apple 5.1.2(i) is the known risk, assumed by the PM). Only "true" or "false" are accepted.
        val locationBlocking = locationBlockingProperty
        require(
            locationBlocking == "true" || locationBlocking == "false",
        ) { "miff.locationBlocking must be true or false" }
        buildConfigField("boolean", "LOCATION_BLOCKING", locationBlocking)
        // Review window: off unless the flag says otherwise; the debug build turns it on (see buildTypes).
        require(
            reviewPromptProperty == null || reviewPromptProperty == "true" || reviewPromptProperty == "false",
        ) { "miff.reviewPrompt must be true or false" }
        buildConfigField("boolean", "REVIEW_PROMPT", reviewPromptProperty ?: "false")
        // Alert of danger: off unless the flag says otherwise; the debug build turns it on (see buildTypes).
        require(
            alertDangerProperty == null || alertDangerProperty == "true" || alertDangerProperty == "false",
        ) { "miff.alertDanger must be true or false" }
        buildConfigField("boolean", "ALERT_DANGER", alertDangerProperty ?: "false")
        // Journal of the notifications of the server: off unless the flag says otherwise; the debug build turns it on (see buildTypes).
        require(
            notifJournalProperty == null || notifJournalProperty == "true" || notifJournalProperty == "false",
        ) { "miff.notifJournal must be true or false" }
        buildConfigField("boolean", "NOTIF_JOURNAL", notifJournalProperty ?: "false")
        // Miff+ purchase: off unless the flag says otherwise; the debug build turns it on (see buildTypes).
        require(
            premiumPurchaseProperty == null || premiumPurchaseProperty == "true" || premiumPurchaseProperty == "false",
        ) { "miff.premiumPurchase must be true or false" }
        buildConfigField("boolean", "PREMIUM_PURCHASE", premiumPurchaseProperty ?: "false")
        // End of a Miff+ subscription (banner and screen "Ce qui sera supprimé"): off unless the flag says otherwise; the debug build turns it on (see buildTypes).
        require(
            premFinProperty == null || premFinProperty == "true" || premFinProperty == "false",
        ) { "miff.premFin must be true or false" }
        buildConfigField("boolean", "PREM_FIN", premFinProperty ?: "false")
        // The fake store exists in the debug build only (see buildTypes).
        require(
            billingFakeProperty == null || billingFakeProperty == "true" || billingFakeProperty == "false",
        ) { "miff.billingFake must be true or false" }
        buildConfigField("boolean", "BILLING_FAKE", "false")
        // Review window, "Peux faire mieux..." (decision of the PM, 2026-11-08): the EXTERNAL FEEDBACK FORM the PM will provide. ONE place: the default value of
        // "miff.feedbackFormUrl" just below: the public Google Forms address given by the PM on 2026-11-13 (a public address, not a secret). Override it with
        // -Pmiff.feedbackFormUrl=... for a test; an EMPTY value (-Pmiff.feedbackFormUrl=) makes the window show its "Merci de nous le dire !" screen with "Nous écrire"
        // instead. HTTPS only (checked here, and again in the app); it is read from BuildConfig ONLY (never from a received link) and opened as it is:
        // nothing about the person (name, e-mail, Miff, position, identifier) is ever added to it, so do not put any in the address.
        val feedbackFormProperty = providers.gradleProperty("miff.feedbackFormUrl")
        val feedbackFormUrl = feedbackFormProperty.getOrElse("https://forms.gle/5EEH4sEfsnCCLzEx7").trim()
        require(
            feedbackFormUrl.isEmpty() || Regex("""https://[^\s"\\$]+""").matches(feedbackFormUrl),
        ) {
            "miff.feedbackFormUrl must be empty or an https:// address (no spaces, quotes, backslashes or dollar signs)"
        }
        buildConfigField("String", "FEEDBACK_FORM_URL", "\"$feedbackFormUrl\"")
        // Durations of the launch (journal line + readout on screen), for the PM. Only the debug and releaseLike builds turn it on.
        buildConfigField("boolean", "STARTUP_METRICS", "false")
        // Periodic offer: no override of the threshold outside the debug build (see buildTypes).
        require(
            periodicPaywallOpeningsProperty == null || Regex("[1-9]").matches(periodicPaywallOpeningsProperty),
        ) { "miff.periodicPaywallOpenings must be a whole number from 1 to 9" }
        buildConfigField("int", "PERIODIC_PAYWALL_OPENINGS_DEBUG", "0")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        // Generates res/xml/locales_config.xml from the res/values-* folders (per-app language, Android 13+).
        // The unqualified res/values folder is English (see res/resources.properties): English is the fallback.
        generateLocaleConfig = true
    }

    signingConfigs {
        // Only created when the four environment variables above are all there (see UPLOAD KEY): otherwise the release stays unsigned.
        if (uploadSigningConfigured) {
            create("release") {
                storeFile = file(uploadSigning.getValue("MIFF_UPLOAD_STORE_FILE"))
                storePassword = uploadSigning.getValue("MIFF_UPLOAD_STORE_PASSWORD")
                keyAlias = uploadSigning.getValue("MIFF_UPLOAD_KEY_ALIAS")
                keyPassword = uploadSigning.getValue("MIFF_UPLOAD_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("boolean", "STARTUP_METRICS", "true")
            buildConfigField("boolean", "REVIEW_PROMPT", reviewPromptProperty ?: "true")
            buildConfigField("boolean", "ALERT_DANGER", alertDangerProperty ?: "true")
            buildConfigField("boolean", "NOTIF_JOURNAL", notifJournalProperty ?: "true")
            buildConfigField("boolean", "PREMIUM_PURCHASE", premiumPurchaseProperty ?: "true")
            buildConfigField("boolean", "PREM_FIN", premFinProperty ?: "true")
            buildConfigField("boolean", "BILLING_FAKE", billingFakeProperty ?: "true")
            buildConfigField("int", "PERIODIC_PAYWALL_OPENINGS_DEBUG", periodicPaywallOpeningsProperty ?: "0")
            // en-XA (long accented text) and ar-XB (right-to-left) pseudo-locales, to test layouts without translations.
            isPseudoLocalesEnabled = true
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Signed with the UPLOAD key only when the release workflow provides it through the environment (see UPLOAD KEY above); unsigned otherwise.
            // Never the debug key. No key is ever committed.
            if (uploadSigningConfigured) signingConfig = signingConfigs.getByName("release")
            // No automatic upload of the R8 mapping to Firebase from a developer machine: a build must never write to
            // the Firebase project. CI will enable it (-Pmiff.uploadCrashlyticsMapping=true) once release builds are shared.
            (this as ExtensionAware).extensions.configure<CrashlyticsExtension>("firebaseCrashlytics") {
                mappingFileUploadEnabled =
                    providers.gradleProperty("miff.uploadCrashlyticsMapping").map { it == "true" }.getOrElse(false)
            }
        }
        // "releaseLike": the RELEASE build (same code, same R8 minification, not debuggable, same release sources: no diagnostic
        // screen, Play Integrity App Check) but signed with the DEBUG key, so that the PM can install it on a phone and compare
        // the launch time with the debug APK. It is a test build: never published, never uploaded anywhere. The debug key is
        // the standard AGP one (on CI, the stable keystore read from a secret by the workflow; nothing secret is in the repository).
        // It adds the launch-duration readout (STARTUP_METRICS), which the real release does not contain.
        create("releaseLike") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
            buildConfigField("boolean", "STARTUP_METRICS", "true")
            (this as ExtensionAware).extensions.configure<CrashlyticsExtension>("firebaseCrashlytics") {
                mappingFileUploadEnabled = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // releaseLike is a release build: it uses the release sources (no diagnostic screen, Play Integrity App Check), not a copy.
    sourceSets {
        getByName("releaseLike") {
            java.directories.add("src/release/java")
            kotlin.directories.add("src/release/java")
            // The manifest of release too (it removes the activity of the review window's library, absent from these builds; see that file).
            manifest.srcFile("src/release/AndroidManifest.xml")
        }
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
        // targetSdk stays at 36 on purpose (Google Play requirement); moving to 37 is a separate, tested decision.
        disable += "OldTargetApi"
        error += setOf("HardcodedText", "MissingTranslation", "ExtraTranslation", "RtlHardcoded")
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
        // Screen tests (Robolectric) need the app resources: they run in testDebugUnitTest only.
        unitTests.isIncludeAndroidResources = true
        // The screen tests (Robolectric) are many: the default heap of the test JVM (512 MB) ran out in CI (OutOfMemoryError in the test worker).
        unitTests.all { it.maxHeapSize = "2g" }
    }
}

// Release keeps only the supported languages from libraries (smaller APK; any other device language falls back to
// English). Debug keeps everything so that the en-XA / ar-XB pseudo-locales work.
// THE LIST OF THE LANGUAGES: it is the registry docs/contracts/i18n-languages.json (ticket I18N-4L). A language missing here is REMOVED from the release APK
// even when its values-xx folder exists (it would work in debug and be absent from the store build): AppLanguageRegistryTest and
// scripts/check-i18n-parity.mjs fail when this list and the registry differ. "pt" is the Portuguese of Portugal and serves every region of Portuguese.
androidComponents {
    for (buildType in listOf("release", "releaseLike")) {
        onVariants(selector().withBuildType(buildType)) { variant ->
            variant.androidResources.localeFilters.addAll("de", "en", "es", "fr", "it", "pt")
        }
    }
}

// The ~2 600 unit tests (a good part of them Robolectric screens that draw and capture images) run in ONE worker JVM: the Gradle default of 512 MB
// ran out of memory ("Java heap space" in a random screen test) once the tests of the Feed photo and the selector were added. 1 GB is enough, free,
// and only the test worker is concerned (the Gradle daemon keeps its own limit in gradle.properties).
tasks.withType<Test>().configureEach { maxHeapSize = "1g" }

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(platform(libs.firebase.bom))

    implementation(libs.androidx.core.ktx)
    // Splash screen API (Android 12+) with a back-port down to minSdk 26: the system launch screen shows the blue
    // background and the "M + i" without the heart; the Compose animation takes over from there.
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    // Baseline Profile (app/src/main/baseline-prof.txt): lets the system pre-compile the start-up path of the app at install time.
    // Official AndroidX library, Apache 2.0, free, a few KB; it only installs the profile shipped in the APK. Already pulled in
    // by Compose, declared here so that the version is ours and visible.
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)

    // "Continuer avec Google": Credential Manager (Google's recommended replacement of the old Sign-In SDK) and the
    // Google ID token helper. Needed by ticket AUTH-1; free, maintained by Google/AndroidX.
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.google.googleid)

    // Onboarding profile step (ONB-2): phone number validation and E.164 formatting (libphonenumber, Apache 2.0, free),
    // and the orientation of the chosen photo (ExifInterface), which is then re-encoded with NO metadata.
    implementation(libs.libphonenumber)
    implementation(libs.androidx.exifinterface)

    // Map with the perimeter of a place (LOC-1): MapLibre Native, BSD-2-Clause, free. See docs/dev/lieux-fournisseurs-gratuits.md.
    implementation(libs.maplibre.android)

    // Geofencing and the fused provider of positions (LOC-2b): Google Play services, free, no key. Justification (PR): the geofencing
    // that keeps working with the app closed and the battery-friendly reports of a move are only offered by this library.
    implementation(libs.play.services.location)
    // Review window (docs/tickets/pop-ins-avis.md): the official Play In-App Review API (library `review`, free, by Google). The code that uses it is behind BuildConfig.REVIEW_PROMPT
    // (false in release): R8 removes it from a release build. Justification in the PR: see libs.versions.toml.
    implementation(libs.play.review)
    // UPDATE-1: the viewfinder of the Update screen (see libs.versions.toml).
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)

    // Frosted glass of the tab bar (TABBAR-GLASS): Haze, blur module only, Apache 2.0, free, version pinned in libs.versions.toml. Justification (PR):
    // blurring what is BEHIND a bar needs a recorded copy of the content and a render effect; Haze is the smallest maintained piece that does it
    // (home-made version = plan B). No network, no permission, no key.
    implementation(libs.haze)
    implementation(libs.haze.blur)

    implementation(libs.firebase.firestore)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)
    // Push (SRV-2): data-only messages from the server, see data/push. Version from the BOM.
    implementation(libs.firebase.messaging)
    // Miff+ purchase (SRV-8A): the two callable functions of billing. Version from the BOM. Justification: see libs.versions.toml.
    implementation(libs.firebase.functions)
    // Google Play Billing Library (SRV-8A): the purchase of the subscription. The code that uses it is behind BuildConfig.PREMIUM_PURCHASE (false in release until the PM deploys the server).
    implementation(libs.billing.ktx)
    // App Check: Play Integrity in release, debug provider in debug (never shipped in release).
    releaseImplementation(libs.firebase.appcheck.playintegrity)
    add("releaseLikeImplementation", libs.firebase.appcheck.playintegrity)
    debugImplementation(libs.firebase.appcheck.debug)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.tooling.preview)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    // Screen tests on the JVM (no emulator needed, runs in CI). Test-only: nothing of this reaches the APK/AAB.
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

run {
    val relaxed = locationBlockingProperty == "false"
    val allowedInRelease = providers.gradleProperty("miff.allowRelaxedLocationInRelease").orNull == "true"
    if (relaxed && !allowedInRelease) {
        tasks.matching { it.name == "preReleaseBuild" || it.name == "preReleaseLikeBuild" }.configureEach {
            doFirst {
                throw GradleException(
                    "miff.locationBlocking=false is not allowed in a release build (the location screen must block). " +
                        "Add -Pmiff.allowRelaxedLocationInRelease=true only if the PM decided to relax it.",
                )
            }
        }
    }
}

run {
    val reviewOnInRelease = reviewPromptProperty == "true"
    val allowedInRelease = providers.gradleProperty("miff.allowReviewPromptInRelease").orNull == "true"
    if (reviewOnInRelease && !allowedInRelease) {
        tasks.matching { it.name == "preReleaseBuild" || it.name == "preReleaseLikeBuild" }.configureEach {
            doFirst {
                throw GradleException(
                    "miff.reviewPrompt=true is not allowed in a release build (the review window must be absent " +
                        "from distributed builds). Add -Pmiff.allowReviewPromptInRelease=true only after the PM " +
                        "reconfirmed the window at the gate \"prêt à soumettre\".",
                )
            }
        }
    }
}

run {
    val alertOnInRelease = alertDangerProperty == "true"
    val allowedInRelease = providers.gradleProperty("miff.allowAlertDangerInRelease").orNull == "true"
    if (alertOnInRelease && !allowedInRelease) {
        tasks.matching { it.name == "preReleaseBuild" || it.name == "preReleaseLikeBuild" }.configureEach {
            doFirst {
                throw GradleException(
                    "miff.alertDanger=true is not allowed in a release build (the alert of danger must be " +
                        "absent from " +
                        "distributed builds until the PM has deployed the rules and the function notifierAlerte). " +
                        "Add -Pmiff.allowAlertDangerInRelease=true only after that deployment.",
                )
            }
        }
    }
}

run {
    val journalOnInRelease = notifJournalProperty == "true"
    val allowedInRelease = providers.gradleProperty("miff.allowNotifJournalInRelease").orNull == "true"
    if (journalOnInRelease && !allowedInRelease) {
        tasks.matching { it.name == "preReleaseBuild" || it.name == "preReleaseLikeBuild" }.configureEach {
            doFirst {
                throw GradleException(
                    "miff.notifJournal=true is not allowed in a release build (the journal of the notifications must " +
                        "not be read by distributed builds until the PM has deployed the rules and the functions). " +
                        "Add -Pmiff.allowNotifJournalInRelease=true only after that deployment.",
                )
            }
        }
    }
}

run {
    val premFinOnInRelease = premFinProperty == "true"
    val allowedInRelease = providers.gradleProperty("miff.allowPremFinInRelease").orNull == "true"
    if (premFinOnInRelease && !allowedInRelease) {
        tasks.matching { it.name == "preReleaseBuild" || it.name == "preReleaseLikeBuild" }.configureEach {
            doFirst {
                throw GradleException(
                    "miff.premFin=true is not allowed in a release build (the banner and the screen of the end of a " +
                        "Miff+ subscription must be absent from distributed builds until the PM decides to publish " +
                        "them, before lighting the deletion of the server: docs/release/README.md). " +
                        "Add -Pmiff.allowPremFinInRelease=true only on that decision.",
                )
            }
        }
    }
}

run {
    val purchaseOnInRelease = premiumPurchaseProperty == "true"
    val allowedInRelease = providers.gradleProperty("miff.allowPremiumPurchaseInRelease").orNull == "true"
    if (purchaseOnInRelease && !allowedInRelease) {
        tasks.matching { it.name == "preReleaseBuild" || it.name == "preReleaseLikeBuild" }.configureEach {
            doFirst {
                throw GradleException(
                    "miff.premiumPurchase=true is not allowed in a release build (the purchase of Miff+ must be " +
                        "absent from distributed builds until the PM has deployed the five functions of billing " +
                        "and created the products in the Play Console). " +
                        "Add -Pmiff.allowPremiumPurchaseInRelease=true only after that.",
                )
            }
        }
    }
}

// A SIGNED release goes to Google Play, which refuses a versionCode it has already seen and any lower one: it must be given on purpose (-Pmiff.versionCode=N,
// done by the release workflow with its run number), never silently derived from the version. The unsigned bundle of the CI is not concerned.
run {
    if (uploadSigningConfigured && explicitVersionCode == null) {
        tasks.matching { it.name == "preReleaseBuild" }.configureEach {
            doFirst {
                throw GradleException(
                    "A signed release needs an explicit version code: add -Pmiff.versionCode=N (a whole number higher than the last one sent to Google Play).",
                )
            }
        }
    }
}
