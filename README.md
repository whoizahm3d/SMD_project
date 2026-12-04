# PennyTrack — Personal Finance & Budget Tracker

PennyTrack is a modern Android Personal Finance & Budget Tracker app developed in **Java + XML** using **SQLite** for offline-first local persistence and **Firebase (Auth & Realtime Database)** for cloud sync.

---

## 🌟 Key Features

1. **Authentication & User Profiles**:
   - User Registration (Name, Gender, Age, Account Name, Email, Password).
   - Firebase Authentication with local SQLite profile cache.
   - Dual-device cloud sync on login (`downloadAllData`).
   - Password reset via Firebase Auth.

2. **Expenses (Debit) & Income (Credit)**:
   - Date-grouped transactions list with daily total header cards ("Today", "Yesterday", date).
   - Filter transactions by Category, Month, or Search query (description/account).
   - Sort High-to-Low and view live filtered total summaries.
   - Dynamic "+ Create New Category" dialog embedded inside transaction forms.
   - **Budget Exceeded Warning**: 3-option warning dialog (Change Budget, Proceed Anyway, Cancel).

3. **Category Budgets**:
   - Set monthly budget limits per expense category.
   - Month/Year selector with independent monthly tracking (past months kept intact).
   - Duplicate budget protection (blocks duplicate entries for the same category/month and opens existing for edit).
   - Visual progress indicators: Green (<80%), Gold/Orange Near Limit (80%–100%), Red Over Limit (>100%).

4. **Financial Reports & Analytics**:
   - Built with **MPAndroidChart** styled for Dark Theme.
   - **Income vs Expenses** Bar Chart.
   - **Expense Distribution** Donut/Pie Chart with center total & category legend.
   - **Monthly Spending Trends** 6-Month Line Chart.
   - **Budget vs Actual** Grouped Bar Chart.
   - Clean empty-state view for periods without data.

5. **Automated Notifications**:
   - Top action bar notification bell with unread dot indicator.
   - Auto-generated alerts for 80% budget warning, 100% budget exceeded, missing monthly budgets reminder, and 30%+ spending increase vs last month.
   - Mark as read, mark all as read, and delete notifications.

---

## 🛠️ Tech Stack & Rules
- **Language**: Java 11 + Native Android XML
- **Navigation**: Activities + Fragments with `TabLayout` + `ViewPager2` (5 main tabs: Home, Debit, Credit, Budget, Reports)
- **Local Database**: SQLite (`SQLiteOpenHelper`)
- **Cloud Backend**: Firebase Authentication & Realtime Database
- **Charts**: MPAndroidChart (`BarChart`, `PieChart`, `LineChart`)
- **UI Design**: Dark Theme (`#121212` background, `#1E1E1E` card surfaces, soft green `#2ECC71` income, soft red `#E74C3C` expenses)

---

## 🚀 Setup & Build Instructions

1. Clone or extract the repository in Android Studio.
2. Ensure `google-services.json` is located inside the `app/` folder.
3. Sync project with Gradle files (**File -> Sync Project with Gradle Files**).
4. Run `app` on an Android Emulator or physical device (Min SDK 24, Target/Compile SDK 37).

---

## Group Members
- Ali Ahmad 23L-2619
- Taha Nawaz 23L-2644
