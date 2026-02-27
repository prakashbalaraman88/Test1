# DezignPool CRM — Interior Design Business App

A modern Android CRM app for interior design businesses, built with Jetpack Compose and a CRED-inspired dark UI.

## Features

### 🎯 Lead Management
- Visual pipeline: New → Contacted → Qualified → Proposal Sent → Negotiation → Won/Lost
- Lead scoring: Hot 🔥 / Warm ☀️ / Cold ❄️ based on budget and timeline
- Complete activity timeline per lead (calls, WhatsApp, notes, meetings)
- Manual lead entry + Meta Ads sync

### 📱 Meta Ads Integration
- Fetch leads from Facebook/Instagram Lead Ads in real-time
- Extract: name, phone, email, project type, budget, location, campaign
- Background sync every 30 minutes via WorkManager
- Push notification for new leads within 30 seconds

### 💬 WhatsApp Automation
- Instant welcome message to new leads
- Scheduled follow-up sequence: Day 1, 3, 7, 14
- Template editor with `{{variable}}` highlighting
- Track delivery via WhatsApp Cloud API webhooks

### 📊 Pipeline & Analytics
- Drag-and-drop Kanban board with horizontal scrolling
- Charts: conversion rate, lead sources, project types, pipeline breakdown
- Custom donut charts drawn with Canvas API

### 🔔 Notifications
- Push notifications for new leads (Firebase FCM)
- Follow-up reminders via WorkManager
- Daily digest with summary stats

## Architecture

```
app/
├── data/
│   ├── local/           # Room DB: LeadDao, ActivityDao, FollowUpDao
│   ├── remote/          # Retrofit: Meta API + WhatsApp Cloud API
│   └── repository/      # LeadRepository, MetaRepository, WhatsAppRepository
├── domain/
│   └── models/          # Lead, Activity, FollowUp, WhatsAppTemplate
├── presentation/
│   ├── navigation/      # Compose Navigation + animated bottom bar
│   ├── screens/         # Dashboard, Leads, Detail, Kanban, Templates, Analytics
│   ├── components/      # GlassCard, StatCard, LeadCard, FilterChip, etc.
│   └── theme/           # CRED-inspired dark theme, colors, typography
├── services/            # FCM, LeadSyncWorker, DailyDigestWorker, BootReceiver
├── di/                  # Hilt modules
└── utils/               # Extensions, Constants
```

## Tech Stack

| Layer | Technology |
|-------|-----------|
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM + Clean Architecture |
| DI | Hilt |
| Database | Room 2.6 |
| Networking | Retrofit + OkHttp |
| Background | WorkManager |
| Notifications | Firebase FCM |
| Auth | Google Sign-In |
| Animations | Spring physics + Compose Animation |

## Design System (CRED-inspired)

| Token | Value |
|-------|-------|
| Background | `#0D0D0D` (Deep Black) |
| Card | `#242424` |
| Accent Purple | `#8B5CF6` |
| Accent Teal | `#14B8A6` |
| Text Primary | `#FFFFFF` |
| Text Secondary | `#A0A0A0` |

- Glassmorphism cards with gradient borders
- Spring physics animations
- Animated bottom navigation bar with pill indicator
- Shimmer loading skeletons
- Shared element transitions on lead cards

## Setup

### 1. Meta Ads API
1. Create a Meta App at [developers.facebook.com](https://developers.facebook.com)
2. Add Facebook Login + Lead Ads permissions
3. Update `app/build.gradle`:
   ```groovy
   buildConfigField "String", "META_APP_ID", '"your_app_id"'
   buildConfigField "String", "META_APP_SECRET", '"your_secret"'
   ```

### 2. WhatsApp Business API
1. Set up WhatsApp Business Cloud API at [business.facebook.com](https://business.facebook.com)
2. Get your Phone Number ID and API token
3. Update `app/build.gradle`:
   ```groovy
   buildConfigField "String", "WHATSAPP_API_TOKEN", '"your_token"'
   buildConfigField "String", "WHATSAPP_PHONE_NUMBER_ID", '"your_phone_id"'
   ```

### 3. Firebase
1. Create a project at [console.firebase.google.com](https://console.firebase.google.com)
2. Add Android app with package `com.dezignpool.crm`
3. Download `google-services.json` and replace the placeholder in `app/`
4. Enable Cloud Messaging

### 4. Build
```bash
./gradlew assembleDebug
```

## Screens

| Screen | Description |
|--------|-------------|
| Dashboard | Stats cards, hot leads strip, pending follow-ups, activity feed |
| Leads List | Search + filter chips, swipe actions (call/WhatsApp), sync button |
| Lead Detail | Hero section, pipeline progress, activity timeline, action buttons |
| Kanban Board | Horizontal scroll, drag-to-move via dropdown, status columns |
| Templates | Template cards with variable highlighting, auto-send toggle |
| Analytics | Donut chart, bar charts, conversion rate, source breakdown |

## Contributing
Built for DezignPool Interior Design. Configure your API keys and you're ready to go!
