# Daily Drop

A fun Android widget app to track daily bathroom counts with friends!

## Features

- **Home Screen Widget**: Tap to increment your count, see friends' counts in real-time
- **Friend Groups**: Easy link sharing to create or join groups
- **Privacy First**: All data auto-deletes after 24 hours
- **Auto-refresh**: Widget updates every 5 minutes
- **Midnight Reset**: Counts automatically reset at midnight

## Current Status: Full Supabase Integration! ✅

The app now includes complete Supabase integration for real-time syncing between friends!

### What Works Now

- Widget with tap-to-increment
- Local Room database (offline support)
- Display name setup
- Group creation/joining
- Auto-refresh every 5 minutes
- Midnight reset
- **Real-time sync with Supabase** 🎉
- **Automatic background sync every 5 minutes**
- **Offline-first architecture**

### Setting Up Supabase

To enable real-time syncing between friends:

1. Create a Supabase project at https://supabase.com
2. Set up the following tables:

```sql
-- Users table
CREATE TABLE users (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  display_name TEXT NOT NULL,
  group_id UUID REFERENCES groups(id),
  created_at TIMESTAMPTZ DEFAULT NOW()
);

-- Groups table
CREATE TABLE groups (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  invite_code TEXT UNIQUE NOT NULL,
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

-- Auto-delete old data
CREATE OR REPLACE FUNCTION delete_old_counts()
RETURNS void AS $$
BEGIN
  DELETE FROM poop_counts WHERE date < CURRENT_DATE;
END;
$$ LANGUAGE plpgsql;

-- Schedule daily cleanup (requires pg_cron extension)
SELECT cron.schedule('cleanup-old-counts', '0 0 * * *', 'SELECT delete_old_counts()');
```

3. Add Supabase credentials to `local.properties`:

```properties
supabase.url=YOUR_SUPABASE_URL
supabase.key=YOUR_SUPABASE_ANON_KEY
```

4. Build and run the app!

**📚 For detailed setup instructions, see [SUPABASE_SETUP.md](SUPABASE_SETUP.md)**

## Building the App

### Prerequisites

- Android Studio Hedgehog or later
- JDK 17
- Android SDK 34

### Steps

1. Open the project in Android Studio
2. Sync Gradle files
3. Build and run on device/emulator
4. Open the app and complete onboarding
5. Long-press home screen → Widgets → Daily Drop
6. Add widget to home screen
7. Tap widget to increment!

## Project Structure

```
app/
├── data/           # Room entities, DAOs, database
├── repository/     # Data access layer
├── ui/             # Compose UI screens
├── widget/         # Widget provider
└── worker/         # Background tasks (refresh, reset)
```

## Tech Stack

- **Kotlin**
- **Jetpack Compose** for UI
- **Room** for local database
- **WorkManager** for scheduling
- **DataStore** for preferences
- **Ktor** (ready for Supabase API)

## Architecture Notes

- Built with multi-group support in mind (users table has `active_group_id`)
- Local-first: app works offline, sync layer can be added later
- Ephemeral data: automatic 24-hour retention policy

## License

MIT License - Feel free to use and modify!
