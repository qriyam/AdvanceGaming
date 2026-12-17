# Advance Gaming — Phase 1 Setup (বাংলা)

## ১. প্রজেক্ট খোলা
1. Android Studio (Ladybug বা নতুন), JDK 17।
2. `AdvanceGaming` ফোল্ডার Open করুন; Gradle wrapper Studio নিজে তৈরি করবে।
3. Sync-এ version নিয়ে অভিযোগ এলে Studio-র প্রস্তাবিত stable version ব্যবহার করুন।

## ২. Firebase সেটআপ
1. console.firebase.google.com এ project তৈরি করুন।
2. Android app যোগ করুন, package name: `com.advancegaming.app`
3. Authentication → Sign-in method → **Email/Password** এবং **Google** চালু করুন।
4. `google-services.json` নামিয়ে `app/` ফোল্ডারে রাখুন (.gitignore-এ আছে)।
5. Debug SHA-1 বের করুন: টার্মিনালে `./gradlew signingReport`, তারপর Firebase → Project settings → Your apps → Add fingerprint।

## ৩. Google Sign-In সেটআপ
1. Google চালু করার পর Firebase Console → Authentication → Sign-in method → Google খুলুন।
2. **Web SDK configuration → Web client ID** কপি করুন।
3. প্রজেক্টের মূল ফোল্ডারের `local.properties` ফাইলে লিখুন:
   `google.web.client.id=আপনার_web_client_id.apps.googleusercontent.com`
4. ID না দিলে Google বাটন চাপলে "এখনো সেট করা হয়নি" বার্তা আসবে, app crash করবে না।

## ৪. যা কোথায়
- Splash: `feature/splash`, Onboarding: `feature/onboarding` (একবার শেষ হলে DataStore-এ সংরক্ষিত)
- Auth: `feature/auth`, `data/auth`
- বাংলা/English লেখা: `res/values/strings.xml` ও `res/values-bn/strings.xml`
- লোগো: `logo_advance_light` (সাদা পটভূমির জন্য), `logo_advance_mark` (কালো পটভূমি/launcher icon)

## ৫. মনে রাখার বিষয়
- Signup-এ বেছে নেওয়া দেশ আপাতত শুধু device-এ রাখা আছে। Phase 2-এ Supabase profile তৈরির সময় server-side যাচাই করে সংরক্ষণ হবে।
- Notification bell Phase 5-এ যোগ হবে।
- Supabase integration Phase 2: Firebase JWT trust সেটআপ লাগবে।

## ৬. ভাষা বদল ও Debug/Release
- Settings → Language থেকে ভাষা বদলানো যায়। Android 13+ এ ফোনের Settings-এও App language দেখা যায়।
- Debug build-এ Prizes স্ক্রিনে নমুনা পেআউট UI চালু থাকে। Release build-এ payout বন্ধ।

## সমস্যা সমাধান: অ্যাপ খোলার সাথে সাথে ক্রাশ
`app/google-services.json` না থাকলে Firebase চালু হয় না। আগে এতে স্প্ল্যাশ স্ক্রিন খুলতেই ক্রাশ হতো।
এখন অ্যাপ ক্রাশ না করে খোলে, তবে সাইন-ইন/সাইন-আপ কাজ করবে না (একটি বার্তা দেখাবে)।
সাইন-ইন চালাতে Firebase Console থেকে `google-services.json` নামিয়ে `app/` ফোল্ডারে রাখুন, তারপর Gradle sync ও clean build দিন।

## Package name
Firebase-এ অ্যাপ নিবন্ধিত হয়েছে `com.nasah.advance.gaming` নামে, তাই `applicationId` এটিই রাখা হয়েছে।
কোডের `namespace` (`com.advancegaming.app`) বদলানো হয়নি, তাই কোনো ফাইল সরাতে হয়নি।
Google Sign-In চালাতে Debug SHA-1 Firebase-এ যোগ করে নতুন `google-services.json` নামান, আর `local.properties`-এ `google.web.client.id` দিন।
