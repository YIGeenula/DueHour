<div align="center">


<!-- Animated Header Banner -->
<img src="https://capsule-render.vercel.app/api?type=waving&color=gradient&customColorList=1,2,9,20,24&height=180&section=header&text=DueHour&fontSize=50&fontAlignY=35&animation=twinkling&desc=Smart%20BNPL%20Installment%20Tracker%20%E2%80%A2%20Koko%20%E2%80%A2%20Mintpay%20%E2%80%A2%20Payzy&descAlignY=62&descSize=18" width="100%" />

<br />

<img src="./DHIcon.png" alt="DueHour App Icon" width="110" />

<br /><br />

<!-- Animated Typing SVG -->
<a href="https://github.com/DueHour">
  <img src="https://readme-typing-svg.demolab.com?font=Inter&weight=600&size=20&duration=3000&pause=1000&color=0EA5E9&center=true&vCenter=true&width=600&lines=Track+Koko%2C+Mintpay+%26+Payzy+Installments;Never+Miss+a+BNPL+Due+Date+Again;Smart+Alerts%2C+Ledger+%26+Home+Screen+Widget" alt="Typing SVG" />
</a>

<br />

![Android](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Material 3](https://img.shields.io/badge/UI-Material%203-0EA5E9?style=for-the-badge&logo=materialdesign&logoColor=white)
![Firebase](https://img.shields.io/badge/Backend-Firestore-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)

</div>

---

## 💳 Supported BNPL Providers

DueHour helps you stay on top of all your **Buy Now, Pay Later (BNPL)** installments in Sri Lanka—and even lets you add custom providers.

<div align="center">
  <table>
    <tr>
      <td align="center" width="220">
        <a href="https://www.paykoko.com/" target="_blank">
          <img src="https://www.paykoko.com/img/logo1.7ff549c0.png" alt="Koko" height="48" />
        </a>
        <br />
        <sub><b>Koko</b></sub>
      </td>
      <td align="center" width="220">
        <a href="https://mintpay.lk/" target="_blank">
          <img src="https://mintpay.lk/_next/image?url=%2Fimg%2Flogo%2FMintpay-Primary-Logo-TC.webp&w=384&q=100" alt="Mintpay" height="48" />
        </a>
        <br />
        <sub><b>Mintpay</b></sub>
      </td>
      <td align="center" width="220">
        <a href="https://payzy.lk/" target="_blank">
          <img src="https://payzy.lk/images/logoWordDark.png" alt="Payzy" height="48" />
        </a>
        <br />
        <sub><b>Payzy</b></sub>
      </td>
    </tr>
  </table>
</div>

---

## ✨ Key Features

- **📊 Financial Overview & Arc** — Visualize your total remaining balance, upcoming dues, and provider-wise breakdown with an interactive Financial Arc and segmented provider bar.
- **📅 Due Calendar** — View upcoming installment due dates at a glance on an interactive monthly calendar.
- **🧾 Installment Plans & Payments** — Create new BNPL plans, track individual installment schedules, view plan details, and record payments effortlessly.
- **📒 Ledger & Report Export** — Browse full transaction history and export your payment reports.
- **🔔 Smart Due Reminders** — Background notifications powered by `WorkManager` so you never miss a payment deadline.
- **📱 Home Screen Widget** — Check your upcoming dues right from your Android home screen.
- **➕ Custom Providers** — Add and manage additional BNPL or installment providers beyond Koko, Mintpay, and Payzy.

---

## 🛠️ Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin |
| **UI Toolkit** | Jetpack Compose + Material 3 |
| **Architecture** | MVVM (`DueHourViewModel`) + StateFlow |
| **Backend / Sync** | Firebase Firestore |
| **Local Storage** | Jetpack DataStore Preferences |
| **Background Jobs** | Android WorkManager (`DueReminderWorker`) |
| **Home Widget** | Android AppWidget (`DueHourWidgetProvider`) |
| **Min / Target SDK** | Android 7.0 (API 24) / Android 15 (API 35) |

---

## 📂 Project Structure

```text
app/src/main/java/com/duehour/app/
├── data/
│   ├── local/          # DeviceIdentityStore (DataStore)
│   ├── model/          # Data models
│   └── remote/         # FirestoreRepository
├── notifications/      # DueReminderWorker & NotificationHelper
├── ui/
│   ├── components/     # FinancialArc, DueCalendarCard, ProviderSegmentedBar
│   ├── screens/        # HomeScreen, PlansScreen, LedgerScreen, SettingsScreen
│   ├── sheets/         # NewPlanSheet, PlanDetailSheet, RecordPaymentSheet, etc.
│   └── theme/          # Material 3 colors, typography & theme
├── util/               # CurrencyFormatter, DateUtils, ScheduleCalculator, ReportExporter
├── viewmodel/          # DueHourViewModel
└── widget/             # DueHourWidgetProvider
```

---

## 🚀 Getting Started

1. **Clone the repository**
   ```bash
   git clone https://github.com/your-username/DueHour.git
   cd DueHour
   ```
2. **Configure Firebase**
   - Place your `google-services.json` inside the `app/` directory.
3. **Build & Run**
   - Open the project in **Android Studio** and sync Gradle, or run from the terminal:
   ```bash
   ./gradlew assembleDebug
   ```

---

<div align="center">
  <!-- Animated Footer -->
  <img src="https://capsule-render.vercel.app/api?type=waving&color=0:0EA5E9,50:1E293B,100:0F172A&height=100&section=footer" width="100%" alt="DueHour Footer" />
</div>
