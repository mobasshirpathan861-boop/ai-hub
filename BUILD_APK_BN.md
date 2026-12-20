# AI HUB – APK Build (বাংলা)

এই প্রজেক্টে দুটি আলাদা Build পথ রাখা হয়েছে।

## ১) Cloud APK Build (GitHub Actions)
1. পুরো `AI_HUB_Android` ফোল্ডারটি নিজের GitHub repository-তে push করুন।
2. GitHub repository → **Actions** → **AI HUB APK Build** খুলুন।
3. **Run workflow** চাপুন এবং `debug` নির্বাচন করুন।
4. Build সফল হলে workflow run-এর **Artifacts** অংশ থেকে `AI-HUB-debug-apk` ডাউনলোড করুন।
5. Release নির্বাচন করলে বর্তমানে **unsigned release APK** তৈরি হবে। নিজের release keystore দিয়ে sign না করা পর্যন্ত সেটি Play Store বা সাধারণ release বিতরণের জন্য প্রস্তুত নয়।

## ২) On-Device APK Build
এটি ফোনের Android/Termux environment-এ সম্ভব হতে পারে, কিন্তু প্রতিটি ফোনে Android SDK build-tools চালানো সমর্থিত নয়।
প্রয়োজন:
- Termux-এর উপযুক্ত পরিবেশ
- JDK 17 (java এবং javac)
- Android SDK command-line tools
- Android SDK Platform 35 এবং Build-Tools 35.x
- SDK লাইসেন্স গ্রহণ এবং পর্যাপ্ত স্টোরেজ/RAM

সব SDK উপাদান ইনস্টল ও `ANDROID_HOME`/`ANDROID_SDK_ROOT` সেট করার পর project root-এ:
`bash tools/build-on-device.sh`

Windows/desktop local build-এর জন্য `tools/build-local.bat` ব্যবহার করুন।

**গুরুত্বপূর্ণ:** এই script প্রয়োজনীয় SDK নিজে ডাউনলোড বা ইনস্টল করে না; আগে SDK environment প্রস্তুত করতে হবে। ZipForge-এর নিজস্ব On-Device compiler যদি JDK/SDK সমর্থন না করে, এই প্রজেক্টের কোড দিয়ে সেই সীমাবদ্ধতা দূর করা যাবে না। তখন Cloud Build ব্যবহার করুন।

## Gradle
- Gradle distribution: 8.9
- Android Gradle Plugin: 8.7.3
- JDK: 17
- Compile SDK: 35
- Wrapper properties এবং launcher script অন্তর্ভুক্ত।

## API Key Manager

The app includes an encrypted local key manager for Gemini, OpenAI, Anthropic (Claude), and DeepSeek. Open the app menu → **API KEY MANAGER** to save or remove a key. Android Keystore protects the encryption key and the saved values are stored as AES/GCM ciphertext. This is key storage only; it does not yet connect chat requests to those providers.
