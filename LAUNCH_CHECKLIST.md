# Daily Drop - Launch Checklist

This document outlines everything needed to take Daily Drop from development to live on the Google Play Store.

## Phase 1: Backend Setup ⚙️

### 1.1 Supabase Configuration
- [ ] Create Supabase account at https://supabase.com
- [ ] Create new project for Daily Drop
- [ ] Run SQL script to create tables (see SUPABASE_SETUP.md)
- [ ] Verify tables created: `users`, `groups`, `poop_counts`
- [ ] Set up RLS policies (currently allow-all is fine)
- [ ] Get Project URL and anon key from Settings → API
- [ ] Add credentials to `local.properties`:
  ```properties
  supabase.url=https://YOUR_PROJECT.supabase.co
  supabase.key=YOUR_ANON_KEY
  ```

### 1.2 Optional: Automatic Data Cleanup
- [ ] Enable pg_cron extension in Supabase
- [ ] Schedule daily cleanup job (see SUPABASE_SETUP.md)

**Estimated Time**: 15-20 minutes

---

## Phase 2: App Development & Testing 🧪

### 2.1 Build Configuration
- [ ] Verify `local.properties` has Supabase credentials
- [ ] Sync Gradle files in Android Studio
- [ ] Run clean build: `./gradlew clean build`
- [ ] Verify no build errors

### 2.2 Functional Testing (Single Device)
Test on emulator or physical device:
- [ ] App launches without crashes
- [ ] Onboarding flow works:
  - [ ] Can enter display name
  - [ ] Can create a group
  - [ ] Invite code is generated
- [ ] Widget can be added to home screen
- [ ] Tapping widget increments count
- [ ] Count persists after app restart
- [ ] Widget shows correct count
- [ ] Midnight reset works (can fast-forward time to test)
- [ ] Data syncs to Supabase (check Table Editor)

### 2.3 Multi-Device Sync Testing
Test with 2 devices (or 1 device + emulator):
- [ ] Device 1: Create group, note invite code
- [ ] Device 2: Join group using invite code
- [ ] Device 1: Increment count
- [ ] Device 2: Wait ~30 seconds, verify count appears
- [ ] Device 2: Increment count
- [ ] Device 1: Verify Device 2's count syncs
- [ ] Test offline mode:
  - [ ] Turn off WiFi/data
  - [ ] Increment counts (should work locally)
  - [ ] Turn on WiFi/data
  - [ ] Verify sync happens automatically

### 2.4 Edge Cases Testing
- [ ] Test with no internet (offline-first)
- [ ] Test rapid increments (5+ taps quickly)
- [ ] Test joining non-existent group code (should fail gracefully)
- [ ] Test with invalid invite code format
- [ ] Test widget after phone restart
- [ ] Test with different time zones

**Estimated Time**: 1-2 hours

---

## Phase 3: App Polish 🎨

### 3.1 App Icons (REQUIRED)
Current issue: No launcher icons set

**Create icons using Android Asset Studio**:
1. Go to https://romannurik.github.io/AndroidAssetStudio/icons-launcher.html
2. Design or upload an icon image
   - Suggested: 💩 emoji or toilet paper roll
   - Size: 512x512px minimum
   - Format: PNG with transparency
3. Generate adaptive icons for all densities
4. Download icon set
5. Replace icons in `app/src/main/res/mipmap-*/`:
   - `ic_launcher.png` (legacy)
   - `ic_launcher_round.png` (round)
   - `ic_launcher_foreground.xml` (adaptive foreground)
   - `ic_launcher_background.xml` (adaptive background)

**Alternative - Quick Method**:
Use a simple emoji:
```bash
# Create directories if they don't exist
mkdir -p app/src/main/res/mipmap-{hdpi,mdpi,xhdpi,xxhdpi,xxxhdpi}

# You can use a simple colored background + emoji as icon
# Or use Android Studio: Right-click res → New → Image Asset
```

### 3.2 Widget Preview Image
Current issue: Widget shows "No preview available" in widget picker

**Create widget preview**:
1. Take screenshot of widget on home screen
2. Crop to widget size
3. Save as `app/src/main/res/drawable/widget_preview.png`
4. Update widget metadata in `app/src/main/res/xml/widget_info.xml`:
   ```xml
   android:previewImage="@drawable/widget_preview"
   ```

### 3.3 UI/UX Polish (Optional but Recommended)
- [ ] Add loading states in onboarding
- [ ] Add error messages for failed operations
- [ ] Improve empty states (no group, no friends)
- [ ] Add haptic feedback on widget tap
- [ ] Add success animation on count increment
- [ ] Polish widget layout (colors, spacing)

**Estimated Time**: 2-4 hours

---

## Phase 4: Release Preparation 📦

### 4.1 Version & Build Configuration
Update `app/build.gradle.kts`:
```kotlin
versionCode = 1      // Increment for each release
versionName = "1.0"  // User-facing version
```

### 4.2 Signing Configuration
Create a release keystore:
```bash
keytool -genkey -v -keystore daily-drop-release.keystore \
  -alias daily-drop -keyalg RSA -keysize 2048 -validity 10000
```

Add to `local.properties`:
```properties
RELEASE_STORE_FILE=../daily-drop-release.keystore
RELEASE_STORE_PASSWORD=your_keystore_password
RELEASE_KEY_ALIAS=daily-drop
RELEASE_KEY_PASSWORD=your_key_password
```

Update `app/build.gradle.kts`:
```kotlin
android {
    signingConfigs {
        create("release") {
            val properties = java.util.Properties()
            properties.load(project.rootProject.file("local.properties").inputStream())

            storeFile = file(properties.getProperty("RELEASE_STORE_FILE"))
            storePassword = properties.getProperty("RELEASE_STORE_PASSWORD")
            keyAlias = properties.getProperty("RELEASE_KEY_ALIAS")
            keyPassword = properties.getProperty("RELEASE_KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}
```

### 4.3 ProGuard Rules
Create/update `app/proguard-rules.pro`:
```proguard
# Keep Kotlin serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Room entities
-keep class com.dailydrop.app.data.** { *; }

# Keep Supabase DTOs
-keep class com.dailydrop.app.network.** { *; }

# Ktor
-keep class io.ktor.** { *; }
```

### 4.4 Build Release APK/Bundle
```bash
# Clean build
./gradlew clean

# Build release bundle (for Play Store)
./gradlew bundleRelease

# Build release APK (for testing/direct distribution)
./gradlew assembleRelease
```

Output files:
- Bundle: `app/build/outputs/bundle/release/app-release.aab`
- APK: `app/build/outputs/apk/release/app-release.apk`

### 4.5 Test Release Build
- [ ] Install release APK on test device
- [ ] Verify all features work
- [ ] Check ProGuard didn't break anything
- [ ] Verify Supabase sync still works

**Estimated Time**: 1-2 hours

---

## Phase 5: Play Store Preparation 📱

### 5.1 Create Developer Account
- [ ] Go to https://play.google.com/console
- [ ] Pay $25 one-time registration fee
- [ ] Complete account setup
- [ ] Agree to terms and conditions

### 5.2 App Listing Content

#### App Title
```
Daily Drop - Track with Friends
```

#### Short Description (80 chars max)
```
Track your daily bathroom visits with friends. Fun widget for your home screen!
```

#### Full Description (4000 chars max)
```
Daily Drop is a fun, privacy-first app that lets you track your daily bathroom counts with friends!

🎯 FEATURES:
• Home screen widget - Just tap to increment
• Friend groups - Share a code to compete with friends
• Real-time sync - See your friends' counts update live
• Privacy-first - All data auto-deletes after 24 hours
• Offline support - Works without internet

🚀 HOW IT WORKS:
1. Add the widget to your home screen
2. Create a group or join your friends
3. Tap the widget each time you go
4. Watch the daily leaderboard update!

🔒 PRIVACY:
Your data is yours. Everything auto-deletes after 24 hours. No emails, no tracking, no ads.

Perfect for:
• Friendly competition
• Health tracking
• Just for fun!

Start your daily tracking journey today! 💩
```

#### Graphics Assets Needed

**App Icon**:
- 512x512 PNG
- High-res version of launcher icon

**Feature Graphic** (1024x500):
- Header image for Play Store listing
- Create using Canva or similar:
  - App name
  - Screenshot of widget
  - Tagline: "Track with friends. Just for fun."

**Screenshots** (Phone: 16:9 or 9:16 ratio):
Minimum 2, maximum 8 screenshots:
1. Widget on home screen showing counts
2. Onboarding screen (display name entry)
3. Group creation/join screen
4. Widget in action (with friend counts)

**Optional - Promotional Video**:
- 30 seconds to 2 minutes
- Show widget usage
- Demonstrate friend sync

### 5.3 Categorization & Details
- [ ] Category: **Lifestyle** or **Health & Fitness**
- [ ] Content rating: Fill out questionnaire (likely E for Everyone)
- [ ] Target audience: **18+** (bathroom humor)
- [ ] Privacy policy: Create simple policy (see template below)

### 5.4 Privacy Policy (Required)
Host on GitHub Pages or create simple page:

```markdown
# Privacy Policy for Daily Drop

Last updated: [Date]

## Data Collection
Daily Drop collects minimal data:
- Display name (chosen by you)
- Daily counts
- Group membership

## Data Storage
- Data is stored locally on your device
- Optional cloud sync via Supabase
- All data auto-deletes after 24 hours

## Data Sharing
- Data is only shared with friends in your group
- No third-party sharing
- No advertising
- No tracking

## Contact
Email: [your-email@example.com]
```

Host URL: Add to app listing

**Estimated Time**: 2-3 hours

---

## Phase 6: Launch! 🚀

### 6.1 Submit to Play Store
1. Upload app bundle (.aab file)
2. Complete store listing
3. Set pricing (Free)
4. Select countries (Worldwide or specific)
5. Submit for review

### 6.2 Review Process
- Google review typically takes 1-7 days
- May get feedback requesting changes
- Fix issues and resubmit if needed

### 6.3 Post-Launch
- [ ] Test download from Play Store
- [ ] Install on fresh device
- [ ] Verify all features work in production
- [ ] Monitor crash reports in Play Console
- [ ] Check Supabase usage/costs

---

## Phase 7: Optional Enhancements 🌟

### Future Features (Post-Launch)
- [ ] Push notifications when friends update
- [ ] Streak tracking (consecutive days)
- [ ] Weekly/monthly stats
- [ ] Custom widget themes
- [ ] Profile pictures
- [ ] Leaderboards
- [ ] Achievement badges

### Analytics (Optional)
- [ ] Add Firebase Analytics
- [ ] Track user engagement
- [ ] Monitor crash reports

### Monetization (Optional)
- [ ] Premium features (themes, stats)
- [ ] Remove ads (if you add ads)
- [ ] Donate/tip option

---

## Quick Start Checklist ✅

**Absolute Minimum to Launch**:
1. ✅ Set up Supabase
2. ✅ Add app icons
3. ✅ Test multi-device sync
4. ✅ Create release build
5. ✅ Create Play Store listing
6. ✅ Submit app

**Time Estimate**: 1-2 days (mostly waiting for review)

---

## Resources

### Tools
- **Icon Generator**: https://romannurik.github.io/AndroidAssetStudio/
- **Graphic Design**: https://www.canva.com
- **Screenshot Frames**: https://screenshots.pro
- **Privacy Policy Generator**: https://www.privacypolicygenerator.info

### Documentation
- **Play Console Help**: https://support.google.com/googleplay/android-developer
- **Supabase Docs**: https://supabase.com/docs
- **Android Publishing**: https://developer.android.com/studio/publish

### Testing
- **Internal Testing**: Use Play Console internal testing track
- **Beta Testing**: Invite friends via beta track
- **Open Testing**: Public beta before full launch

---

## Known Issues to Fix

From NEXT_STEPS.md:
1. **Widget Preview** - Need to add icon (see Phase 3.1)
2. **First Launch** - Widget shows "No data" until onboarding (expected behavior)
3. **Time Zones** - Midnight reset uses device timezone (acceptable for v1)

---

## Support & Troubleshooting

If issues arise during launch:
1. Check Play Console for rejection reasons
2. Review Android Developer Policy
3. Test on multiple devices/Android versions
4. Check Supabase logs for API issues

**Questions?** Review:
- [README.md](README.md) - General overview
- [SUPABASE_SETUP.md](SUPABASE_SETUP.md) - Backend setup
- [SUPABASE_INTEGRATION_COMPLETE.md](SUPABASE_INTEGRATION_COMPLETE.md) - Technical details

---

**Good luck with your launch!** 🎉💩🚀
