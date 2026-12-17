# Advance Gaming — Progress ও বাকি কাজ

_সর্বশেষ আপডেট: Frontend ধাপ ৩ শেষ + Design রাউন্ড ১ + Frontend প্রয়োজনীয় ফিচারসমূহ সম্পন্ন (Build ও Unit Test ১০০% সফল)_

## ℹ️ স্ট্যাটাস ও সতর্কতা
- প্রজেক্টটি Gradle এবং Android SDK 35 দিয়ে সফলভাবে Build ও টেস্ট করা হয়েছে। সব ২৪টি Unit Test পাস করেছে (`BUILD SUCCESSFUL`)।
- Dependency version গুলো `gradle/libs.versions.toml`-এ।
- বর্তমানে business data নমুনা (প্রতিটিতে "Sample data" ট্যাগ)। আসল backend Phase 2 থেকে শুরু হবে।

## ✅ সম্পন্ন

### Phase 1 (foundation)
- Gradle (Kotlin DSL, version catalog), Hilt, Compose, Material 3, Navigation
- Design system, Splash, Onboarding, Login/Signup, Firebase Auth, Google Sign-In
- লোগো variant, adaptive launcher icon, বাংলা + English

### Frontend ধাপ ১
- Home, Tournaments (search/filter/sort), Tournament details, Register (confirm dialog)
- Paid entry বন্ধ

### Frontend ধাপ ২
- My Matches, Match details (Room ID/password শুধু publish হলে, আলাদা API-তে), Leaderboard
- Teams (create, invite, remove, captain), Duo/Squad registration-এ team যাচাই

### Frontend ধাপ ৩
- Notifications: তালিকা, unread বিন্দু, "সব পড়া হয়েছে", bell-এ badge সংখ্যা, deep link (শুধু অনুমোদিত route, `DeepLinks.isSafe`)
- Profile: avatar, নাম, দেশ, Free Fire UID, email যাচাইয়ের অবস্থা, মেনু, লগআউট নিশ্চিতকরণ
- Edit profile (UID: ৮–১২ সংখ্যা); **UID ছাড়া টুর্নামেন্টে রেজিস্ট্রেশন হয় না**
- Email verification স্ক্রিন (পাঠানো + "আমি যাচাই করেছি")
- Prizes ও Payout UI (wallet নয়): prize তালিকা, bKash/Nagad method যোগ (নম্বর masked), payout request, status badge (৬টি)
  - **Release build-এ payout বন্ধ** ("এখনো চালু হয়নি" বার্তা); শুধু **debug build-এ** নমুনা prize দিয়ে UI প্রিভিউ চালু
  - পরিমাণ client থেকে যায় না (শুধু prize id + method id); টাকা integer minor unit-এ
- Settings: ভাষা (System/English/বাংলা, app-এর ভেতর থেকে), notification preference (DataStore), Privacy/Terms/Rules, সংস্করণ
- Support: FAQ (৪টি), যোগাযোগ ফর্ম
- Legal পেজ: Privacy, Terms, Tournament rules (**খসড়া, আইনি পর্যালোচনা দরকার**; স্ক্রিনে "খসড়া" ট্যাগ আছে)
- Account delete স্ক্রিন: DELETE লিখে নিশ্চিত করা, Firebase identity মোছে, recent-login ত্রুটি সামলায়
- Unit test লেখা: `TournamentFilterTest`, `Step2Test`, `Step3Test` (**চালানো হয়নি**)


### Design উন্নয়ন রাউন্ড ১ (ধাপ ৩-এর পরে)
- Theme: নতুন রঙের ভূমিকা (AccentSoft/AccentDark), পূর্ণ typography scale, shape, সাদা sheet/dialog, selected chip নরম বেগুনি
- আইকন: `material-icons-extended` যোগ; Bottom nav-এ Filled/Outlined আইকন (Home, EmojiEvents, SportsEsports, Leaderboard, Person)
- নতুন component: `IconTile`, `DateTile`, `StatTile`, `InfoLine`, `AccentPill`, `countdownText` ("শুরু হবে ২ দিন ৩ ঘণ্টা পর"); Empty/Error state-এ আইকন
- Home: গাঢ় বেগুনি Featured hero card, আইকনসহ Solo/Duo/Squad কার্ড, Match কার্ডে তারিখের ঘর
- Tournament card: format আইকন, তারিখ ও অঞ্চলের লাইন, slot bar
- Tournament details: hero, ৩টি stat tile, আইকনসহ তথ্যের সারি, পুরস্কারে পদক রঙ, ক্রমিক নিয়ম
- My Matches কার্ড: তারিখের ঘর; Leaderboard: top-3 podium + বাকিদের table
- Login/Signup: লোগো, ইনপুটে আইকন, "অথবা" বিভাজক; Onboarding: বড় আইকন-বৃত্ত, লম্বা dot indicator; Splash: হালকা fade-in
- Profile/Settings: আইকন-ঘরসহ মেনু সারি; Notifications: ধরন অনুযায়ী রঙিন আইকন, না-পড়া কার্ডে নরম পটভূমি

### ⏳ Design-এর বাকি (পরের রাউন্ডের জন্য)
- [ ] আপনি app চালিয়ে যা পছন্দ হয়নি তার তালিকা (screenshot দিলে সবচেয়ে ভালো)
- [x] Custom font (Hind Siliguri বাংলা ফন্ট ইন্টিগ্রেশন সম্পন্ন — Regular, Medium, SemiBold, Bold)
- [ ] Skeleton loading, শূন্য অবস্থার ছবি/illustration
- [x] Dark theme (AgColorsDark প্যালেট + DarkColors স্কিম + Settings-এ System/Light/Dark টগল)
- [ ] বড় স্ক্রিন/ট্যাবলেট layout; ছোট স্ক্রিনে (320dp) পরীক্ষা
- [ ] Accessibility পরীক্ষা (TalkBack, contrast, touch target)
- [ ] Teams, Tournaments-এর filter sheet, Prizes স্ক্রিনে একই ভাষায় আরও পালিশ

## ⏳ বাকি — Frontend-এর ছোট কাজ
- [ ] Compose UI test (Login, Signup, Home navigation, Registration, Notifications, Profile, Prize request)
- [x] Offline অবস্থার আলাদা ব্যানার (NetworkMonitor + animated OfflineBanner ইন্টিগ্রেটেড)
- [x] Login/Signup-এ "Terms" ও "Privacy" লেখা ক্লিকযোগ্য লিংক করা (AppNavGraph-এ Routes.LEGAL ইন্টিগ্রেটেড)
- [x] Result dispute জমা দেওয়ার UI (Match details-এ dispute সাবমিশন ও স্ট্যাটাস ট্র্যাকিং)
- [x] Participant list UI (Tournament details-এ রেজিস্টার্ড খেলোয়াড় ও দলের তালিকা)
- [x] Tournament banner ও avatar-এ Coil ইমেজ লোডার (Coil AsyncImage ইন্টিগ্রেটেড, Storage URL সাপোর্ট)
- [x] Logout-এ নমুনা repository-র state পরিষ্কার (SessionManager দিয়ে সব sample repository মেমোরি রিসেট)
- [ ] Bahasa Melayu (পরে)
- [ ] Release-এর আগে: app signing, ProGuard নিয়ম পরীক্ষা, ছবির আকার/performance

## ⏳ বাকি — Backend (পরের বড় কাজ)
- [ ] **Phase 2:** Supabase project, PostgreSQL migration (২০টি core table), RLS, Storage policy
- [ ] Firebase JWT ↔ Supabase identity trust (third-party auth) সেটআপ, identity mapping table
- [ ] Firebase token server-side verification; account deletion-এ সার্ভারের ডেটা মোছা (এখন শুধু Firebase identity মোছে)
- [ ] **Phase 3:** Tournament/Team/Registration আসল repository + atomic slot reservation (RPC)
- [ ] **Phase 4:** Match, Room publish (শুধু eligible participant), Result, Leaderboard (server-side score)
- [ ] **Phase 5:** Notification table, FCM, event-driven notification
- [ ] **Phase 6:** Admin Dashboard (web) + role (Player/Moderator/Tournament Admin/Finance Admin/Super Admin), audit log
- [ ] **Phase 7:** Prize allocation, Payout request workflow (no-wallet), admin approve/reject/paid
- [ ] **Phase 8:** Integration ও security test, build verification

## 🔒 আইনি/নীতিগত (এখনো বাকি)
- Paid entry ও cash prize চালুর আগে Bangladesh ও Malaysia-র আইন, Google Play policy ও payment provider-এর শর্ত যাচাই (আইনজীবী/পরামর্শদাতা দরকার)
- Privacy Policy, Terms, Rules-এর খসড়া আইনি পর্যালোচনা
- Server-side feature flag থাকতে হবে (শুধু UI লুকানো যথেষ্ট নয়)

## 🧩 জানা সীমাবদ্ধতা (নমুনা মোডের)
- Registration/Team/Match/Profile edit/Payout সব memory-তে; app বন্ধ করলে মুছে যায়
- নমুনা: invite করা খেলোয়াড় সঙ্গে সঙ্গে Active হয় (আসলে accept লাগবে)
- নমুনা: `t5` (Live) ও `t6` (Completed) আগে থেকে registered
- নমুনা: Support বার্তা কোথাও যায় না
- Signup-এর দেশ এখনো server-এ যায় না (device-এ রাখা)
- Notification তৈরি হয় না registration ইত্যাদি থেকে (সার্ভার না থাকায়)
- FLAG: ভাষা বদলালে activity নতুন করে তৈরি হয় (স্বাভাবিক)

## ✋ আপনাকে (মালিককে) যা করতে হবে
- Firebase project + `google-services.json` + SHA-1 (বিস্তারিত `docs/SETUP_BN.md`)
- Google Web client ID → `local.properties`
- Backend শুরুর আগে: Supabase project তৈরি (URL ও anon key দেবেন; service-role key কখনো app-এ বা chat-এ নয়)
- আসল transparent লোগো (PNG/SVG) থাকলে দিন
- আইনি পরামর্শ: paid entry/cash prize ও Terms/Privacy

## 📜 সিদ্ধান্তের নোট
- UI → ViewModel → Repository interface; আসল ও নমুনা implementation Hilt module দিয়ে বদলানো যায়
- সময় UTC-তে; UI-তে Bangladesh (GMT+6) / Malaysia (GMT+8)
- টাকা float-এ নয় (integer minor unit)
- Slot/score/eligibility/payout পরিমাণের চূড়ান্ত গণনা সবসময় server-এ; client শুধু দেখায়
- Room তথ্য ও payout নম্বর কোথাও log করা হয় না; payout নম্বর masked
- MainActivity এখন `AppCompatActivity` (ভাষা বদলের জন্য), theme `Theme.AppCompat.Light.NoActionBar`

---

## 🎨 সেশন ৫ — ডিজাইন পলিশ, বাংলা কাস্টম ফন্ট, ডার্ক মোড, Coil ও অফলাইন হ্যান্ডলিং (২০২৬-১০-২৬)

### সম্পন্ন কাজসমূহ:
1. **বাংলা কাস্টম ফন্ট (Hind Siliguri)**:
   - ৪টি TTF ফাইল (`hind_siliguri_regular.ttf`, `hind_siliguri_medium.ttf`, `hind_siliguri_semibold.ttf`, `hind_siliguri_bold.ttf`) `res/font/`-এ সংরক্ষিত।
   - `core/designsystem/Theme.kt`-এ `HindSiliguriFamily` সংজ্ঞায়িত এবং সম্পূর্ণ Material 3 `Typography` স্কেলের সাথে যুক্ত।
2. **ডার্ক থিম (Dark Theme)**:
   - `AgColorsDark` কালার প্যালেট ও পূর্ণাঙ্গ Material 3 `DarkColors` (darkColorScheme) তৈরি।
   - `Theme.kt`-এর `AdvanceGamingTheme`-এ `darkTheme: Boolean` সমর্থন যুক্ত।
   - `ColorSpecTest.kt`-এ Light ও Dark কালার স্পেকের ইউনিট টেস্ট যুক্ত ও পাস।
3. **থিম মোড সংরক্ষণ ও সেটিংস স্ক্রিন টগল**:
   - `UserPrefsRepository.kt`-এ DataStore ভিত্তিক `themeMode` ("system" | "light" | "dark") Flow ও `setThemeMode()` ফাংশন যুক্ত।
   - `MainActivity.kt`-এ `themeMode` স্টেট পর্যবেক্ষণ করে গতিশীলভাবে Light/Dark/System থিম পরিবর্তন।
   - `SettingsScreen.kt`-এ System, Light ও Dark পছন্দের জন্য interactive FilterChip যুক্ত।
4. **Coil ইমেজ লোডার**:
   - `libs.versions.toml`-এ `coil = "2.7.0"` এবং `coil-compose` যুক্ত।
   - `app/build.gradle.kts`-এ `libs.coil.compose` ডিপেন্ডেন্সি যোগ।
   - `Tournament` মডেলে `bannerUrl: String?` এবং `UserProfile` মডেলে `avatarUrl: String?` যোগ।
   - `TournamentDetailsScreen.kt`-এ Hero ব্যানারে Coil `AsyncImage` যুক্ত।
   - `ProfileScreen.kt`-এ ব্যবহারকারীর প্রোফাইল অ্যাভাটারে Coil `AsyncImage` ও টেক্সট ফলব্যাক যুক্ত।
5. **অফলাইন হ্যান্ডলিং (Offline Handling)**:
   - `core/network/NetworkMonitor.kt`-এ `ConnectivityManager.NetworkCallback` দিয়ে রিয়েল-টাইম `isOnline` Flow তৈরি (@Singleton)।
   - `core/designsystem/OfflineBanner.kt`-এ মসৃণ অ্যানিমেশনযুক্ত (`slideInVertically`/`slideOutVertically`) সতর্কবার্তা ব্যানার ও CloudOff আইকন।
   - `MainScreen.kt`-এ `MainViewModel`-এর মাধ্যমে অফলাইন অবস্থা পর্যবেক্ষণ ও শীর্ষভাগে `OfflineBanner` প্রদর্শন।
   - `AndroidManifest.xml`-এ `ACCESS_NETWORK_STATE` অনুমতি নিশ্চিত।
6. **দ্বিভাষিক টেক্সট স্ট্রিং (Bilingual Strings)**:
   - `values/strings.xml` এবং `values-bn/strings.xml`-এ থিম এবং অফলাইন সংক্রান্ত সব টেক্সট যোগ করা হয়েছে।
7. **টেস্টিং ও ভেরিফিকেশন**:
   - `testDebugUnitTest` সম্পূর্ণ সফল (সবগুলো Unit Test সহ `BUILD SUCCESSFUL in 2m 28s` / `BUILD SUCCESSFUL in 34s`)।

---

## 🚀 সেশন ৬ — অ্যাপ ব্যবহার নির্দেশিকা, ডেটা ক্লিনআপ, সুপার অ্যাডমিন ও বিল্ড ভেরিফিকেশন (২০২৬-১০-২৭)

### সম্পন্ন কাজসমূহ:
1. **সুপার অ্যাডমিন সিস্টেম (Super Admin)**:
   - `core/admin/AdminConfig.kt` তৈরি করা হয়েছে যেখানে `mr.ariyanahmad@gmail.com`-কে সুপার অ্যাডমিন হিসেবে নির্ধারণ করা হয়েছে (`isAdmin()` ফাংশন)।
   - `UserProfile` মডেলে `isAdmin` প্রোপার্টি যুক্ত করা হয়েছে।
   - `ProfileScreen.kt`-এ অ্যাডমিন ব্যবহারকারীদের জন্য বিশেষ "Admin" ব্যাজ এবং ভেরিফাইড অ্যাডমিন প্রিভিউ কার্ড (`VerifiedUser` আইকনসহ) যুক্ত করা হয়েছে।
2. **অ্যাপ ব্যবহার নির্দেশিকা ও টিউটোরিয়াল (App Guide)**:
   - নতুন `feature/guide/AppGuideScreen.kt` তৈরি করা হয়েছে যেখানে ৮টি প্রয়োজনীয় বিষয়ের বিস্তারিত নির্দেশিকা রয়েছে (টুর্নামেন্ট বাছাই ও নিয়ম, ফ্রি ফায়ার UID, ডুও/স্কোয়াড টিম তৈরি, কাস্টম রুম আইডি ও পাসওয়ার্ড, পয়েন্ট ও স্কোরিং সিস্টেম, ফলাফল নিয়ে আপত্তি/Dispute, প্রাইজ ও পেমেন্ট পদ্ধতি, এবং ফেয়ার প্লে রুলস)।
   - সহজে পড়ার জন্য মসৃণ অ্যাকর্ডিয়ন (Expandable/Collapsible কার্ড) ইন্টারফেস।
   - হোম পেজের কুইক অ্যাক্সেস কার্ড, সেটিংস পেজের "About & Legal" মেনু এবং সাপোর্ট পেজের শীর্ষভাগ থেকে এক ক্লিকেই এই নির্দেশিকায় যাওয়ার ব্যবস্থা রাখা হয়েছে।
3. **ফেক ডেটা ও এআই ভাব দূরীকরণ (Realistic Data Polishing)**:
   - `SampleRepository.kt` থেকে পূর্ব-নির্ধারিত ফেক টুর্নামেন্ট রেজিস্ট্রেশন (`t5`, `t6`) সরানো হয়েছে। নতুন অ্যাকাউন্টে এখন সম্পূর্ণ স্বচ্ছ ও ফ্রেশ ডেটা প্রদর্শিত হবে।
   - টুর্নামেন্টের কাল্পনিক/ডামি বর্ণনা পরিবর্তন করে ফ্রি ফায়ার গেমপ্লে উপযোগী বাস্তবসম্মত বাংলা বিবরণ (বারমুডা, পারগেটরি, কালাহারি ম্যাপ ইত্যাদি) যুক্ত করা হয়েছে।
   - কাল্পনিক বিজয়ী তালিকা খালি করা হয়েছে (`getRecentWinners() -> emptyList()`) এবং প্রাথমিক নোটিফিকেশনকে প্রাতিষ্ঠানিক স্বাগত বার্তায় রূপান্তর করা হয়েছে।
   - লিডারবোর্ডের প্লেয়ার ও টিম নামগুলোকে বাস্তবসম্মত গেমিং নামে সাজানো হয়েছে।
4. **গুগল সাইন-ইন ও ক্লায়েন্ট আইডি অটো-ডিটেকশন**:
   - `build.gradle.kts`-এ `resolveGoogleWebClientId()` হেল্পার যুক্ত করা হয়েছে, যা `google-services.json` থেকে স্বয়ংক্রিয়ভাবে Web Client ID সংগ্রহ করতে পারে।
5. **ইউনিট টেস্ট ও বিল্ড ভেরিফিকেশন**:
   - `Models3.kt`, `SupportScreen.kt` এবং টেস্ট কোডের ইমপোর্ট ও রেফারেন্স ফিক্স করা হয়েছে।
   - সব ইউনিট টেস্ট সফলভাবে পাস হয়েছে (`.\gradlew testDebugUnitTest` -> `BUILD SUCCESSFUL in 2m 13s`)।
   - সম্পূর্ণ ডিবাগ এপিকে জেনারেট করা হয়েছে (`.\gradlew assembleDebug` -> `BUILD SUCCESSFUL in 1m 16s`, এপিকে পাথ: `app/build/outputs/apk/debug/app-debug.apk`)।

---

## 🔑 সেশন ৭ — গুগল সাইন-ইন (Google Sign-In) চূড়ান্ত কনফিগারেশন ও বিল্ড (২০২৬-১০-২৮)

### সম্পন্ন কাজসমূহ:
1. **Firebase কনফিগারেশন ফাইল ইন্টিগ্রেশন**:
   - ব্যবহারকারীর প্রদত্ত `google-services (1).json` (প্রজেক্ট: `gamig-consol`, প্যাকেজ: `com.nasah.advance.gaming`) ফাইলটি `app/google-services.json`-এ স্থাপন করা হয়েছে।
   - এতে ক্লায়েন্টের SHA-1 সার্টিফিকেট ফিংগারপ্রিন্ট (`19:08:F8:C5:B4:03:55:F7:16:AC:54:97:87:FA:80:14:A2:07:DE:ED`) ও ক্লায়েন্ট টাইপ ৩ (Web Client) সফলভাবে অন্তর্ভুক্ত রয়েছে।
2. **Web Client ID কনফিগারেশন**:
   - `local.properties`-এ `google.web.client.id=599311941173-jsjdb1tk0qh8bgp6b0irkfroah0isksi.apps.googleusercontent.com` যুক্ত করা হয়েছে।
   - `app/build.gradle.kts`-এর `resolveGoogleWebClientId()` স্ক্রিপ্ট রিফ্যাক্টর করে নির্ভুল ও ত্রুটিমুক্ত করা হয়েছে, যাতে সরাসরি Web Client ID (`client_type: 3`) স্বয়ংক্রিয়ভাবে লোড হয়ে `BuildConfig.GOOGLE_WEB_CLIENT_ID`-তে পৌঁছায়।
3. **বিল্ড ও টেস্ট সম্পন্ন**:
   - `testDebugUnitTest` সফল (`BUILD SUCCESSFUL in 3m 22s`)।
   - `assembleDebug` সফল (`BUILD SUCCESSFUL in 2m 49s`)।
   - গুগল সাইন-ইন সক্ষম সম্পূর্ণ ডিবাগ APK প্রস্তুত: `app/build/outputs/apk/debug/app-debug.apk`।

---

## 💎 সেশন ৮ — আইওএস-স্টাইল গ্লাস নেভিগেশন বার, সুপার অ্যাডমিন প্যানেল, ফেক ডেটা ক্লিন ও গুগল সাইন-ইন সমাধান (২০২৬-১০-২৮)

### সম্পন্ন কাজসমূহ:
1. **সুপার অ্যাডমিন ড্যাশবোর্ড ও কন্ট্রোল প্যানেল (`AdminPanelScreen.kt`)**:
   - সম্পূর্ণ নতুন `feature/admin/AdminPanelScreen.kt` তৈরি করা হয়েছে।
   - এতে অ্যাডমিনের জন্য রয়েছে:
     - **লাইভ কাস্টম রুম ও পাসওয়ার্ড প্রকাশনা**: অ্যাডমিন যেকোনো টুর্নামেন্টের ম্যাচের জন্য রুম আইডি ও পাসওয়ার্ড এন্ট্রি দিয়ে "Publish Room" বাটনে চাপলে খেলোয়াড়দের ম্যাচে সাথে সাথে রুম আইডি ও পাসওয়ার্ড দৃশ্যমান হয়।
     - **টুর্নামেন্ট স্ট্যাটাস নিয়ন্ত্রণ**: যেকোনো টুর্নামেন্টের অবস্থা Registration Open / Live / Completed-এ পরিবর্তন করার ব্যবস্থা।
     - **নোটিশ ও অ্যানাউন্সমেন্ট পোস্টার**: হোম পেজে তাৎক্ষণিক নোটিশ পোস্ট করার সুবিধা।
     - **ডিসপিউট ও রিপোর্ট হ্যান্ডলিং**: প্লেয়ারদের অভিযোগ দেখা ও সমাধান।
   - `ProfileScreen.kt`-এ শুধুমাত্র সুপার অ্যাডমিন (`mr.ariyanahmad@gmail.com`) লগইন অবস্থায় থাকলে অ্যাডমিন কার্ডটি ক্লিকযোগ্য হয়ে সরাসরি অ্যাডমিন প্যানেল ওপেন হয় এবং প্রোফাইল মেনুতে "Super Admin Control" অপশন দৃশ্যমান হয়।
2. **আইওএস স্টাইল ফ্লোটিং গ্লাস নেভিগেশন বার (`AgGlassNavigationBar.kt`)**:
   - পুরানো ফ্ল্যাট ও টাইট নেভিগেশন বার বাদ দিয়ে আইওএস ১৭/১৮ ধাঁচের প্রিমিয়াম ফ্লোটিং ফ্রস্টেড গ্লাস (Glassmorphic) বার তৈরি করা হয়েছে।
   - ফ্লোটিং ক্যাপসুল শেপ (`RoundedCornerShape(32.dp)`), ফ্রস্টেড গ্লাস ব্যাকগ্রাউন্ড ও বর্ডার, ড্রপ শ্যাডো এবং অ্যাক্টিভ ট্যাবে বাউন্সি স্প্রিং অ্যানিমেশন সহ গ্লোয়িং পিল ব্যাকগ্রাউন্ড যুক্ত।
   - টেক্সট ট্রাঙ্কেশন ("Leaderboar") সমস্যা সমাধান করে সুন্দর সুষম লেবেল ("Home", "Tournaments", "Matches", "Rank", "Profile" / "হোম", "টুর্নামেন্ট", "ম্যাচ", "র‍্যাংক", "প্রোফাইল") করা হয়েছে যা যেকোনো স্ক্রিনেই কখনোই কেটে যাবে না।
3. **ফেক ডেটা সম্পূর্ণ ক্লিনআপ**:
   - হোম স্ক্রিন থেকে ফেক "Live 100/100 slots filled", "Registration closed", "Full" টুর্নামেন্ট সরিয়ে সব টুর্নামেন্টকে রেজিস্ট্রেশনের জন্য উন্মুক্ত (`RegistrationOpen`) এবং ০ জয়েনড স্লটে সেট করা হয়েছে।
   - লিডারবোর্ড থেকে কাল্পনিক ডামি খেলোয়াড় তালিকা সরানো হয়েছে; টুর্নামেন্ট সমাপ্তি বা ফলাফল ঘোষণার আগ পর্যন্ত লিডারবোর্ড সম্পূর্ণ ফ্রেশ ও ক্লিন এম্পটি স্টেট দেখাবে।
4. **গুগল সাইন-ইন ডায়াগনস্টিকস ও সমাধান**:
   - `GoogleSignInHelper.kt`-এ বিস্তারিত লগিং যুক্ত এবং ক্রেনডেনশিয়াল ম্যানেজার রিকোয়েস্ট অপ্টিমাইজেশন করা হয়েছে।
   - `AuthViewModel.kt`-এ বিস্তারিত `errorMessage` এবং `LoginScreen.kt`-এ গুগল বাটনের নিচে তাৎক্ষণিক দৃশ্যমান ত্রুটি বার্তা দেখানোর ব্যবস্থা করা হয়েছে।
5. **বিল্ড ও টেস্ট**:
   - সকল ইউনিট টেস্ট সফল: `testDebugUnitTest` -> `BUILD SUCCESSFUL in 33s` (২৫টি টেস্ট পাস)।
   - নতুন এপিকে বিল্ড সফল: `assembleDebug` -> `BUILD SUCCESSFUL in 50s`।
   - এপিকে পাথ: `app/build/outputs/apk/debug/app-debug.apk`।
