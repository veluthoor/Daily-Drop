# Supabase Integration Guide

This guide shows you how to add real-time sync to Daily Drop using Supabase.

## Prerequisites

- Supabase account (free tier works)
- Project URL and anon key from Supabase dashboard
- App already working locally

## Step 1: Create Supabase Schema

Copy-paste this SQL into your Supabase SQL Editor:

```sql
-- Enable UUID extension
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- Groups table (create first due to foreign keys)
CREATE TABLE groups (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  invite_code TEXT UNIQUE NOT NULL,
  created_at TIMESTAMPTZ DEFAULT NOW()
);

-- Users table
CREATE TABLE users (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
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

-- Indexes for performance
CREATE INDEX idx_poop_counts_date ON poop_counts(date);
CREATE INDEX idx_users_group ON users(group_id);
CREATE INDEX idx_groups_invite ON groups(invite_code);

-- Auto-delete old data
CREATE OR REPLACE FUNCTION delete_old_counts()
RETURNS void AS $$
BEGIN
  DELETE FROM poop_counts WHERE date < CURRENT_DATE;
END;
$$ LANGUAGE plpgsql;

-- Enable Row Level Security
ALTER TABLE users ENABLE ROW LEVEL SECURITY;
ALTER TABLE groups ENABLE ROW LEVEL SECURITY;
ALTER TABLE poop_counts ENABLE ROW LEVEL SECURITY;

-- RLS Policies (permissive for MVP - tighten later)
CREATE POLICY "Users can view all users" ON users FOR SELECT USING (true);
CREATE POLICY "Users can insert themselves" ON users FOR INSERT WITH CHECK (true);
CREATE POLICY "Users can update themselves" ON users FOR UPDATE USING (true);

CREATE POLICY "Anyone can view groups" ON groups FOR SELECT USING (true);
CREATE POLICY "Anyone can create groups" ON groups FOR INSERT WITH CHECK (true);

CREATE POLICY "Users can view counts in their group" ON poop_counts
  FOR SELECT USING (
    user_id IN (
      SELECT id FROM users WHERE group_id = (
        SELECT group_id FROM users WHERE id = user_id
      )
    )
  );

CREATE POLICY "Users can insert their own counts" ON poop_counts
  FOR INSERT WITH CHECK (true);

CREATE POLICY "Users can update their own counts" ON poop_counts
  FOR UPDATE USING (true);
```

## Step 2: Configure App

Add your Supabase credentials to `local.properties`:

```properties
supabase.url=https://xxxxx.supabase.co
supabase.key=your-anon-key-here
```

## Step 3: Update build.gradle.kts

Add this to `app/build.gradle.kts` in the `defaultConfig` block:

```kotlin
android {
    defaultConfig {
        // ... existing config

        // Load Supabase credentials
        val properties = Properties()
        properties.load(project.rootProject.file("local.properties").inputStream())

        buildConfigField("String", "SUPABASE_URL", "\"${properties.getProperty("supabase.url")}\"")
        buildConfigField("String", "SUPABASE_KEY", "\"${properties.getProperty("supabase.key")}\"")
    }

    buildFeatures {
        buildConfig = true  // Enable BuildConfig
    }
}
```

## Step 4: Create Supabase Client

Create `app/src/main/java/com/dailydrop/app/network/SupabaseClient.kt`:

```kotlin
package com.dailydrop.app.network

import com.dailydrop.app.BuildConfig
import io.ktor.client.*
import io.ktor.client.engine.android.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

object SupabaseClient {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        isLenient = true
    }

    val client = HttpClient(Android) {
        install(ContentNegotiation) {
            json(json)
        }

        defaultRequest {
            url(BuildConfig.SUPABASE_URL + "/rest/v1/")
            header("apikey", BuildConfig.SUPABASE_KEY)
            header("Authorization", "Bearer ${BuildConfig.SUPABASE_KEY}")
            contentType(ContentType.Application.Json)
        }
    }
}
```

## Step 5: Create API Models

Create `app/src/main/java/com/dailydrop/app/network/ApiModels.kt`:

```kotlin
package com.dailydrop.app.network

import kotlinx.serialization.Serializable

@Serializable
data class ApiUser(
    val id: String,
    val display_name: String,
    val group_id: String? = null,
    val created_at: String
)

@Serializable
data class ApiGroup(
    val id: String,
    val invite_code: String,
    val created_at: String
)

@Serializable
data class ApiPoopCount(
    val user_id: String,
    val count: Int,
    val date: String,
    val last_updated: String
)
```

## Step 6: Implement Sync Repository

Create `app/src/main/java/com/dailydrop/app/repository/SupabaseRepository.kt`:

```kotlin
package com.dailydrop.app.repository

import com.dailydrop.app.network.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.*

class SupabaseRepository {
    private val client = SupabaseClient.client

    suspend fun syncUser(user: ApiUser): Result<ApiUser> = try {
        val response = client.post("users") {
            setBody(user)
        }
        Result.success(response.body())
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun syncGroup(group: ApiGroup): Result<ApiGroup> = try {
        val response = client.post("groups") {
            setBody(group)
        }
        Result.success(response.body())
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun syncCount(count: ApiPoopCount): Result<Unit> = try {
        client.post("poop_counts") {
            setBody(count)
            parameter("on_conflict", "user_id,date")
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getGroupCounts(groupId: String, date: String): Result<List<ApiPoopCount>> = try {
        val response = client.get("poop_counts") {
            parameter("date", "eq.$date")
            parameter("user_id", "in.(select id from users where group_id=eq.$groupId)")
        }
        Result.success(response.body())
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getGroupByInviteCode(inviteCode: String): Result<ApiGroup?> = try {
        val response = client.get("groups") {
            parameter("invite_code", "eq.$inviteCode")
            parameter("limit", "1")
        }
        val groups: List<ApiGroup> = response.body()
        Result.success(groups.firstOrNull())
    } catch (e: Exception) {
        Result.failure(e)
    }
}
```

## Step 7: Update PoopRepository

Modify `PoopRepository.kt` to call Supabase after local updates:

```kotlin
// Add this to PoopRepository class
private val supabaseRepo = SupabaseRepository()

suspend fun incrementCount() {
    val userId = getCurrentUserId() ?: return
    val today = getCurrentDate()
    val timestamp = System.currentTimeMillis()

    // Update locally
    poopCountDao.incrementOrCreate(userId, today, timestamp)

    // Sync to Supabase
    val count = poopCountDao.getCountForUserAndDate(userId, today)
    count?.let {
        supabaseRepo.syncCount(
            ApiPoopCount(
                user_id = it.userId,
                count = it.count,
                date = it.date,
                last_updated = it.lastUpdated.toString()
            )
        )
    }
}
```

## Step 8: Add Sync Worker

Create `app/src/main/java/com/dailydrop/app/worker/SyncWorker.kt`:

```kotlin
package com.dailydrop.app.worker

import android.content.Context
import androidx.work.*
import com.dailydrop.app.DailyDropApplication
import com.dailydrop.app.repository.SupabaseRepository
import java.util.concurrent.TimeUnit

class SyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as DailyDropApplication
        val supabase = SupabaseRepository()

        // Get current group and fetch latest counts
        // Update local database
        // Refresh widget

        return Result.success()
    }

    companion object {
        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<SyncWorker>(
                15, TimeUnit.MINUTES
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "supabase_sync",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
```

## Testing the Integration

1. **Clear app data** to start fresh
2. **Create account** - will sync to Supabase
3. **Check Supabase** - verify user and group in database
4. **Install on second device** - join with invite code
5. **Increment counter** - should sync within 15 minutes

## Troubleshooting

**401 Unauthorized**: Check your anon key in `local.properties`

**No data syncing**: Check RLS policies in Supabase - they might be too restrictive

**Duplicate keys**: Use `on_conflict` parameter in upsert operations

## Production Considerations

1. **Tighten RLS policies** - restrict based on user authentication
2. **Add authentication** - Supabase Auth for proper user management
3. **Error handling** - retry failed sync operations
4. **Conflict resolution** - handle concurrent updates
5. **Rate limiting** - don't spam Supabase API

## Cost Estimate

Supabase free tier includes:
- 500MB database
- 2GB bandwidth
- 50,000 monthly active users

For your use case (minimal data, 24hr retention), free tier should handle hundreds of active users.
