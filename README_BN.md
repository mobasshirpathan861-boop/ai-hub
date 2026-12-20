# AI HUB – Native Plugin UI (Android)

## এই সংস্করণে যা আছে
- Chat-style home screen এবং message composer
- বাম পাশের hamburger menu
- আলাদা Plugins page
- `+` বাটন দিয়ে AI provider connector catalog খোলা
- ChatGPT, Gemini, Claude, Canva AI, Perplexity, Microsoft Copilot, DeepSeek এবং Poe যোগ করার UI
- Installed connector থেকে active provider নির্বাচন
- Developer credit: **MD Mobasshir Pathan**
- Telegram: https://t.me/Pathan_premium_apps_store

## গুরুত্বপূর্ণ সীমাবদ্ধতা
এই build-এ provider-গুলো **launcher/connectors** হিসেবে যোগ হয়। `OPEN` চাপলে সংশ্লিষ্ট AI-এর official website খোলে। ChatGPT, Gemini, Claude বা Canva-র AI model-কে একই chat box-এর ভেতরে চালাতে তাদের অনুমোদিত SDK/API বা অন্য official integration প্রয়োজন হতে পারে। এই প্রজেক্ট কোনো private API ব্যবহার করে না, login তথ্য সংগ্রহ করে না এবং prompt স্বয়ংক্রিয়ভাবে বাইরের সেবায় পাঠায় না।

এখানে `+` দিয়ে provider যোগ করা মানে অ্যাপের connector তালিকায় যোগ করা; arbitrary third-party APK/DEX code ডাউনলোড করে চালানো নয়। নিরাপত্তার জন্য remote code execution যোগ করা হয়নি।

## Build
1. Android Studio-তে `AI_HUB_Android` folder খুলুন।
2. Gradle sync সম্পন্ন করুন।
3. Build > Build Bundle(s) / APK(s) > Build APK(s) নির্বাচন করুন।

Minimum SDK: 24 (Android 7.0)

\n## Build Setup (Updated)\n
- Gradle 8.9 launcher scripts (`gradlew`, `gradlew.bat`) and wrapper properties are included.
- JDK 17 is required.
- Local build: `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`).
- GitHub Actions workflow: `.github/workflows/android-build.yml` builds the debug APK in the cloud and uploads it as an artifact.
- The “On-Device APK Compilation” warning is about the build app/device environment, not a missing Android app source file. This project cannot install JDK/Android SDK into that external build app automatically; use Android Studio or the included GitHub Actions workflow.


## Build options
দুটি build পদ্ধতির পূর্ণ নির্দেশনা `BUILD_APK_BN.md` ফাইলে আছে। Cloud workflow: `.github/workflows/android-build.yml`; On-device helper: `tools/build-on-device.sh`। On-device build-এর আগে JDK 17 ও Android SDK প্রস্তুত করতে হবে।

## API Key Manager

- Open the left menu and tap **API KEY MANAGER**.
- Choose Gemini, OpenAI, Anthropic (Claude), or DeepSeek.
- Paste the provider's API key and tap **SAVE KEY**. Use **REMOVE** to delete it.
- Keys are encrypted locally with an AES/GCM key held by Android Keystore; the app does not display saved keys again.
- This manager only securely stores/removes keys. Provider API request integration is not yet connected, so saving a key alone will not make the chat return AI answers. Do not put real keys in screenshots, source code, or public repositories.
