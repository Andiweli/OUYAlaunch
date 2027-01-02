# OUYAlaunch <br/> Lightweight launcher for OUYA Android console

> Fast, OUYA-themed Android launcher for the **OUYA** micro-gaming-console with favorites, genre tabs, and automatic icon caching.

[![Latest release](https://img.shields.io/github/v/release/andiweli/OUYAlaunch?label=latest%20APK)](https://github.com/andiweli/OUYAlaunch/releases/latest)
[![Platform](https://img.shields.io/badge/platform-OUYA%20(Android%204.1.2)-orange)](https://github.com/andiweli/OUYAlaunch)
[![minSdk](https://img.shields.io/badge/minSdk-16-brightgreen)](https://github.com/andiweli/OUYAlaunch)
[![Language](https://img.shields.io/badge/language-Java-blue)](https://github.com/andiweli/OUYAlaunch)

[![Join The Lair on Discord](https://img.shields.io/badge/Discord-The%20Lair-5865F2?logo=discord&logoColor=white)](https://discord.gg/AB3WVBqD5G)
[![Support via PayPal](https://img.shields.io/badge/Support%20via-PayPal-0070BA?logo=paypal&logoColor=white)](https://paypal.me/andiweli)


**OUYAlaunch** is a custom home-screen replacement for the **OUYA** Android micro-console.  
It focuses on a clean, OUYA-styled UI, fast navigation with the OUYA controller and a lightweight code base that runs smoothly on the original hardware.

<img width="100%" alt="image" src="https://github.com/user-attachments/assets/ffa3af32-f796-4e6e-acfc-8233935abb7f" />

---

## ✨ Features

- 🎨 **OUYA-styled, clean UI**
  - Color scheme and layout designed specifically for the OUYA.
  - Custom buttons and logos drawn for a cohesive console look.
  - Optional "wobbly" game tiles.

- ⚡ **Fast and lightweight**
  - Optimized for the OUYA’s Android 4.1.2 base.
  - Caches app icons for quick grid rendering.

- 🕹️ **Controller-only navigation**
  - Designed to be fully controllable with the OUYA gamepad (no mouse/keyboard required).
  - All management actions are mapped to the OUYA face buttons and shoulder triggers.

- 📁 **Automatic app discovery via `ouya_icon.png`**
  - On first launch, OUYAlaunch scans **all installed apps** for an `ouya_icon.png` somewhere in their `res/` folders.
  - Icons are cached so the launcher grid stays responsive even with many installed games.

- ⭐ **Favorites and genre tabs**
  - Apps are organized into multiple tabs (Favorites + 6 genres).
  - By default, all newly detected apps land in the second tab **“Casual”**, so you can re-organize them at your own pace.
  - Rename all genre tabs via OUYA-button config overlay.

- 🏷️ **Optional settings**
  - Choose from a 3x3, 3x4, 4x3 or 4x4 tile layout.
  - New "wobbly" grid-tiles, zoom tiles and custom background.
  - Enable or disable the button help bottom left.

---

## 🖼 Screenshot

<img width="1920" height="1080" alt="ouyalaunch-201-1" src="https://github.com/user-attachments/assets/b9ce5be7-e68c-46c8-a402-4a155a5f42a6" />

<img width="1920" height="1080" alt="ouyalaunch-201-2" src="https://github.com/user-attachments/assets/6e1a6a61-ac08-4a1a-a658-52ba3fda304b" />

<img width="1920" height="1080" alt="ouyalaunch-201-3" src="https://github.com/user-attachments/assets/a0108d2f-a328-4fb3-9754-7a878f572522" />

<img width="1920" height="1080" alt="ouyalaunch-201-4" src="https://github.com/user-attachments/assets/e0666553-a184-4738-8b28-98e60a631e96" />


---

## 🚀 How it works (first launch & app scan)

On the **first launch**:

1. OUYAlaunch scans all installed apps on the console.
2. For each package it looks for an `ouya_icon.png` anywhere inside the app’s `res/` folder.
3. Matching icons are **cached** so the launcher can draw the app grid quickly.
4. Every found app is initially placed into the **“Casual”** tab (second tab) — you can then move each app into the genre that fits best.

This makes OUYAlaunch a good drop-in replacement for the stock OUYA launcher while still respecting the familiar OUYA icon convention.

---

## 🎮 Controller mapping

OUYAlaunch does not have a classic “settings” menu.  
Instead, you control everything with the OUYA controller buttons:

- **O** – Launch the selected app  
- **U** – Move the selected app to a selected genre tab 
- **Y** – Delete an app
- **A** – Mark / unmark an app as **Favorite**

Navigation and global actions:

- **L1 / R1** – Switch between tabs (Favorites + genre tabs)  
- **L2 / R2** - Switch between gaming tabs and system tabs (new since 1.9.0)
- **L2 + R2 (pressed together)** – Rescan all installed apps (rebuilds the cache)  
- **D-Pad / Left stick / Right stick** – Move selection in the app grid  

Everything in the launcher can be reached using only the OUYA controller.

---

## 🧩 Renaming genre tabs (obsolete since 1.9.0)

Since version **1.5+**, you can rename the six genre tabs using a JSON file created by the launcher on first scan.

The config file is stored at:

    sdcard/android/data/com.ast.ouyalaunch

Inside that folder you will find a JSON file that looks like this:

    {
      "Favorites": "Favorites",
      "Genre1": "Casual",
      "Genre2": "Action",
      "Genre3": "Racing",
      "Genre4": "Simulation",
      "Genre5": "RPG",
      "Genre6": "Apps"
    }

- Do **not** rename the keys (`"Genre1"` ... `"Genre6"`).  
- Only change the **values** on the right side (e.g. `"Racing"`, `"Apps"` etc.).  
- You can edit the file directly on the OUYA with a file manager such as *Total Commander* or on a PC and then copy it back.

The launcher will read these values and update the tab titles the next time it runs.

---

## 📦 Installation (ready-to-use APK)

If you just want to use OUYAlaunch on your OUYA without touching the source code:

1. Go to the **Releases** section:  
   👉 **[Download the latest OUYAlaunch APK](https://github.com/andiweli/OUYAlaunch/releases/latest)**
2. Copy the APK to your OUYA (via USB drive, network share, or browser).  
3. Install the APK on your OUYA.  
4. When you press the **OUYA / Home** button, select OUYAlaunch as your launcher (and mark it as default if you want it to fully replace the stock launcher).

You can check the detailed version history in the included `changelog.txt` file or directly on GitHub.

---

## 🛠 Build from source

If you want to modify OUYAlaunch or build it yourself:

- **Minimum Android version:** SDK 16 (Android 4.1.x – matching the OUYA firmware)  
- **IDE:** Android Studio **4.0.1** or newer  
- **Language:** Java  

### Steps

1. Clone the repository:

       git clone https://github.com/andiweli/OUYAlaunch.git
       cd OUYAlaunch

2. Open the project in **Android Studio 4.0.1+**.  
3. Let Gradle sync and resolve dependencies.  
4. Build the APK (menu: Build → Make Project or Build Bundle(s) / APK(s)).  
5. Deploy the resulting APK to your OUYA.

The project is optimized for SDK 16 so it stays compatible with the original OUYA system software.

---

## ❤️ Support

If you enjoy this project and would like to support my work, you can make a small contribution via PayPal.

Your support helps me spend more time maintaining existing projects, fixing bugs, improving compatibility, and working on new features.

[![Support via PayPal](https://img.shields.io/badge/Support%20via-PayPal-0070BA?logo=paypal&logoColor=white)](https://paypal.me/andiweli)

[![Join The Lair on Discord](https://img.shields.io/badge/Discord-The%20Lair-5865F2?logo=discord&logoColor=white)](https://discord.gg/AB3WVBqD5G)

Thank you for your support!

---

## ℹ️ About

**OUYAlaunch**  
Lightweight and fast launcher for the **OUYA Android micro-gaming-console**.  
Created as a side project to give the OUYA a clean, console-style launcher focused on games and controller-only navigation.

If you find OUYAlaunch useful, consider giving the repo a ⭐ on GitHub so more OUYA owners can discover it.

---

## 🔎 Keywords / topics

_ouya • android • launcher • home screen • couch gaming • micro-console • favorites • genres • ouya_icon • custom launcher_
