# Advance Gaming

Free Fire Tournament Management অ্যাপ (Android, Kotlin, Jetpack Compose, Material 3)।
লক্ষ্য বাজার: বাংলাদেশ ও মালয়েশিয়া। ট্যাগলাইন: **Compete. Climb. Conquer.**

> 📌 **নতুন chat-এ কাজ চালিয়ে যেতে:** এই project-এর zip আপলোড করে লিখুন:
> "docs/PROGRESS_BN.md পড়ে বাকি কাজ চালিয়ে যাও।"
> Claude আগের কথোপকথন মনে রাখে না, তাই এই ফাইলই project-এর স্মৃতি।

## বর্তমান অবস্থা (সংক্ষেপে)
- ✅ Phase 1 (foundation): Auth UI + Firebase Auth, design system, navigation, splash, onboarding, বাংলা/English
- ✅ Frontend ধাপ ১–৩: Home, Tournaments, Details, Register, My Matches, Room lock, Leaderboard, Teams, Notifications, Profile, Prize/Payout UI, Settings (ভাষা), Support, Legal, Account delete
- ⏳ Backend (Supabase, RLS, Firebase–Supabase identity): এখনো শুরু হয়নি
- ⚠️ কোড এখনো কোনো মেশিনে build/test করে দেখা হয়নি (বিস্তারিত PROGRESS_BN.md-তে)

পুরো তালিকা: [`docs/PROGRESS_BN.md`](docs/PROGRESS_BN.md)
Setup: [`docs/SETUP_BN.md`](docs/SETUP_BN.md)

## প্রজেক্ট কাঠামো
```
app/src/main/java/com/advancegaming/app/
  core/designsystem   রং, theme, reusable component (AgCard, AgBadge...)
  core/navigation     Splash/Onboarding/Auth নেভিগেশন
  core/common|utils   UiState, সময় formatter (BD GMT+6 / MY GMT+8)
  domain/             model, repository interface, filter logic
  data/auth           Firebase Auth
  data/tournaments    SampleRepository (নমুনা তথ্য)
  data/sample         নমুনা Leaderboard ও Team
  data/prefs          DataStore (onboarding, pending country)
  feature/            splash, onboarding, auth, main(bottom nav), home,
                      tournaments, tournamentdetails, mymatches, leaderboard, teams,
                      notifications, profile, prizes, settings, support, legal
```

## মূল নিয়ম
- UI সব তথ্য `domain/repository`-র interface থেকে নেয়। এখন implementation নমুনা (`isSample = true`)।
  Supabase আসলে শুধু implementation বদলাবে, UI নয়।
- Room ID/password আলাদা API থেকে আসে, ম্যাচ model-এ নেই (publish-এর আগে client-এ যায় না)।
- Paid entry ও cash prize বন্ধ থাকবে যতক্ষণ আইনি/Google Play অনুমোদন নিশ্চিত না হয়।
- কোনো secret/credential repo-তে রাখা হয় না (`google-services.json`, `local.properties` .gitignore-এ)।
