# Supabase Integration Setup Guide

This guide will walk you through setting up Supabase for Daily Drop to enable real-time syncing between friends.

## What's Been Implemented

The Supabase integration includes:

### 1. Network Layer (`app/src/main/java/com/dailydrop/app/network/`)
- **SupabaseClient.kt** - Ktor HTTP client with authentication
- **SupabaseDtos.kt** - Data transfer objects for API calls
- **SupabaseRepository.kt** - API methods for users, groups, and counts

### 2. Updated Repository (`app/src/main/java/com/dailydrop/app/repository/`)
- **PoopRepository.kt** - Enhanced with sync methods
  - Auto-syncs count increments to Supabase
  - Syncs user creation to cloud
  - Syncs group creation/joining
  - Background sync method `syncFromSupabase()`

### 3. Background Sync Worker (`app/src/main/java/com/dailydrop/app/worker/`)
- **SupabaseSyncWorker.kt** - Periodic sync every 5 minutes
  - Only runs when network is available
  - Auto-retry on failure
  - Can trigger manual sync with `SupabaseSyncWorker.syncNow(context)`

### 4. Build Configuration
- Added Kotlin serialization plugin
- Added Ktor logging support
- BuildConfig fields for Supabase credentials

## Step 1: Create Supabase Project

1. Go to [https://supabase.com](https://supabase.com)
2. Create a new account or sign in
3. Click "New Project"
4. Fill in:
   - **Name**: DailyDrop (or any name you prefer)
   - **Database Password**: Choose a strong password (save this!)
   - **Region**: Choose closest to your users
5. Click "Create new project"
6. Wait 2-3 minutes for setup to complete

## Step 2: Create Database Tables

1. In your Supabase project dashboard, go to **SQL Editor**
2. Click **New query**
3. Copy and paste the following SQL:

```sql
-- Enable UUID extension
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- Groups table (create first since users references it)
CREATE TABLE groups (
  id UUID PRIMARY KEY,
  invite_code TEXT UNIQUE NOT NULL,
  created_at TIMESTAMPTZ DEFAULT NOW()
);

-- Users table
CREATE TABLE users (
  id UUID PRIMARY KEY,
  display_name TEXT NOT NULL,
  group_id UUID REFERENCES groups(id),
  created_at TIMESTAMPTZ DEFAULT NOW()
);

-- Poop counts table
CREATE TABLE poop_counts (
  user_id UUID REFERENCES users(id),
  count INTEGER DEFAULT 0,
  date DATE NOT NULL,
  last_updated TIMESTAMPTZ DEFAULT NOW(),
  PRIMARY KEY (user_id, date)
);

-- Indexes for faster queries
CREATE INDEX idx_poop_counts_date ON poop_counts(date);
CREATE INDEX idx_users_group ON users(group_id);
CREATE INDEX idx_groups_invite_code ON groups(invite_code);

-- Auto-delete old counts function
CREATE OR REPLACE FUNCTION delete_old_counts()
RETURNS void AS $$
BEGIN
  DELETE FROM poop_counts WHERE date < CURRENT_DATE;
END;
$$ LANGUAGE plpgsql;

-- Enable Row Level Security (RLS)
ALTER TABLE users ENABLE ROW LEVEL SECURITY;
ALTER TABLE groups ENABLE ROW LEVEL SECURITY;
ALTER TABLE poop_counts ENABLE ROW LEVEL SECURITY;

-- RLS Policies (allow all for now - can be tightened later)
CREATE POLICY "Enable all for users" ON users FOR ALL USING (true);
CREATE POLICY "Enable all for groups" ON groups FOR ALL USING (true);
CREATE POLICY "Enable all for poop_counts" ON poop_counts FOR ALL USING (true);

-- Grant permissions
GRANT ALL ON users TO anon, authenticated;
GRANT ALL ON groups TO anon, authenticated;
GRANT ALL ON poop_counts TO anon, authenticated;
```

4. Click **Run** (or press Ctrl+Enter)
5. Verify success - you should see "Success. No rows returned"

## Step 3: Get Your Supabase Credentials

1. In your Supabase project, go to **Project Settings** (gear icon in sidebar)
2. Click on **API** in the left menu
3. You'll see two important values:
   - **Project URL** (looks like `https://xxxxxxxxxx.supabase.co`)
   - **anon public** key (under "Project API keys")
4. **Copy both values** - you'll need them in the next step

## Step 4: Configure Local Properties

1. In your Android Studio project, open the `local.properties` file at the project root
2. Add these two lines (replace with your actual values):

```properties
supabase.url=https://YOUR_PROJECT_URL.supabase.co
supabase.key=YOUR_ANON_PUBLIC_KEY_HERE
```

**Example:**
```properties
supabase.url=https://abcdefghijk.supabase.co
supabase.key=eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImFiY2RlZmdoaWprIiwicm9sZSI6ImFub24iLCJpYXQiOjE3MDQ3NjcyMDAsImV4cCI6MjAyMDM0MzIwMH0.abcdefghijklmnopqrstuvwxyz123456789
```

3. **Save the file**
4. **Important**: `local.properties` is already in `.gitignore`, so your credentials won't be committed to git

## Step 5: Build and Test

1. **Sync Gradle Files**
   - Click "Sync Now" in the banner that appears, or
   - File → Sync Project with Gradle Files

2. **Build the App**
   ```bash
   ./gradlew build
   ```

3. **Run on Device/Emulator**
   - Make sure you have internet connectivity
   - Install and launch the app
   - Complete onboarding (set display name, create/join group)

4. **Test Syncing**
   - Install app on two devices (or one device + emulator)
   - Device 1: Create a group and note the invite code
   - Device 2: Join the group using the invite code
   - Device 1: Tap widget to increment count
   - Wait 5 minutes (or trigger manual sync - see below)
   - Device 2: Should see updated count from Device 1!

## How Syncing Works

### Automatic Syncing
- **On User Actions**: Immediately syncs when you:
  - Increment count
  - Create user
  - Create group
  - Join group
- **Background Sync**: Every 5 minutes automatically pulls latest data from Supabase

### Manual Sync (For Testing)
You can trigger an immediate sync from code:
```kotlin
SupabaseSyncWorker.syncNow(context)
```

### Offline Support
The app still works perfectly offline! All features work locally:
- Local Room database stores everything
- When internet is available, changes sync automatically
- If sync fails, app retries up to 3 times

## Verifying Data in Supabase

1. Go to Supabase dashboard
2. Click **Table Editor** in sidebar
3. Select `users`, `groups`, or `poop_counts` tables
4. You should see data appearing as you use the app!

## Troubleshooting

### Build Errors

**Error: "Unresolved reference: BuildConfig"**
- Solution: Make sure you've synced Gradle after adding credentials
- File → Sync Project with Gradle Files

**Error: "Cannot find symbol: SUPABASE_URL"**
- Solution: Check that `local.properties` has the correct format
- No quotes needed around the values
- Make sure the file is in the project root (not in `/app`)

### Runtime Errors

**Logs show "Supabase not configured"**
- Solution: Verify `local.properties` has both `supabase.url` and `supabase.key`
- Rebuild the app after adding credentials

**401 Unauthorized errors**
- Solution: Check that you're using the **anon public** key, not the service role key
- The anon key is safe to embed in the app

**Data not syncing**
- Check internet connectivity
- Check WorkManager logs: `adb logcat | grep SupabaseSyncWorker`
- Verify tables were created in Supabase
- Check RLS policies allow access

### Checking Logs

View sync activity in Android Studio Logcat:
```
Filter: SupabaseSyncWorker
```

Or via command line:
```bash
adb logcat | grep Supabase
```

## Optional: Schedule Daily Cleanup

To automatically delete data older than 24 hours:

1. Install pg_cron extension in Supabase:
   - Go to **Database** → **Extensions**
   - Search for "pg_cron"
   - Enable it

2. Run this SQL in SQL Editor:
```sql
SELECT cron.schedule(
  'delete-old-poop-counts',
  '0 0 * * *',
  'SELECT delete_old_counts()'
);
```

This runs daily at midnight UTC and deletes counts older than today.

## Security Considerations

### Current Setup (Development)
- RLS policies allow all access with anon key
- Suitable for testing and personal use

### Production Hardening (Optional)
If deploying publicly, consider:

1. **Tighten RLS Policies**:
```sql
-- Users can only see users in their group
CREATE POLICY "Users can see group members" ON users
  FOR SELECT USING (
    group_id IN (
      SELECT group_id FROM users WHERE id = auth.uid()
    )
  );

-- Users can only update their own counts
CREATE POLICY "Users can update own counts" ON poop_counts
  FOR ALL USING (user_id = auth.uid());
```

2. **Add Authentication**:
- Use Supabase Auth for user sign-in
- Replace anon key usage with authenticated sessions

3. **Rate Limiting**:
- Enable Supabase rate limiting in project settings
- Prevents abuse of API

## What's Next?

### Features You Could Add
- **Push Notifications**: Notify when friends update their count
- **Leaderboards**: Weekly/monthly rankings
- **Streak Tracking**: Days in a row
- **Profile Pictures**: Store in Supabase Storage
- **Multiple Groups**: Switch between friend groups

### Code Locations
- **Add API methods**: `SupabaseRepository.kt`
- **Modify sync logic**: `PoopRepository.kt`
- **Change sync frequency**: `SupabaseSyncWorker.kt` (SYNC_INTERVAL_MINUTES constant)

## Support

If you run into issues:
1. Check the troubleshooting section above
2. Review logs with `adb logcat | grep Supabase`
3. Verify Supabase tables and RLS policies
4. Check that `local.properties` credentials are correct

Happy syncing! 🚀💩
