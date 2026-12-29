<div align="center">

# Trash Removal

**100% मुफ़्त, गैर-लाभकारी, ओपन-सोर्स Android कैरियर ब्लोटवेयर और टेलीमेट्री क्लीनर**

[![Android CI](https://github.com/FreddyRamirez202/trash-removal/actions/workflows/ci.yml/badge.svg)](https://github.com/FreddyRamirez202/trash-removal/actions/workflows/ci.yml)
[![लाइसेंस: GPL v3](https://img.shields.io/badge/License-GPLv3-emerald.svg)](../LICENSE)
[![Android API](https://img.shields.io/badge/Android-7.0%20से%2015%2B%20(API%2024--34)-blue.svg)](#अनुकूलता)
[![ज़ीरो टेलीमेट्री](https://img.shields.io/badge/INTERNET%20अनुमति-नहीं-brightgreen.svg)](#गोपनीयता-गारंटी)

**अन्य भाषाओं में पढ़ें:**  
[English](../README.md) | [Español](README.es.md) | [中文 (简体)](README.zh.md) | **हिन्दी** | [العربية](README.ar.md)

</div>

---

## उद्देश्य (Objective)
**Trash Removal** दुनिया भर के Android उपयोगकर्ताओं को बिना रूट और कोर ऑपरेटिंग सिस्टम को छुए बिना कैरियर/ऑपरेटर ब्लोटवेयर, साइलेंट ऐप इंस्टॉलर (*Digital Turbine / DT Ignite*, *ironSource Aura / AppCloud*, *Meta App Installer*) और अनावश्यक OEM टेलीमेट्री को हटाने, फ्रीज़ करने या वापस लाने में मदद करता है।

## मिशन (Mission)
एक सरल, पारदर्शी, **100% मुफ़्त और गैर-लाभकारी (Non-Profit)** ओपन-सोर्स APK के माध्यम से मोबाइल गोपनीयता (Privacy) को सभी के लिए सुलभ बनाना, जो उपयोगकर्ता का कोई भी डेटा एकत्र नहीं करता।

## विज़न (Vision)
एक ऐसी दुनिया जहाँ स्मार्टफोन पूरी तरह से उनके मालिकों के हों — बिना अवांछित कैरियर ऐप्स और बैकग्राउंड ट्रैकिंग के, जबकि OS, SIM/eSIM, कॉल और सुरक्षा 100% सुरक्षित रहें।

---

## गोपनीयता गारंटी
- **कोई `INTERNET` अनुमति नहीं:** GitHub Actions CI द्वारा स्वतः सत्यापित (`aapt2 dump permissions`)।
- **कोई विज्ञापन नहीं, कोई ट्रैकर नहीं:** **GNU GPL v3.0** (Copyright © 2026) के तहत 100% ओपन-सोर्स।
- **पूरी तरह ऑफ़लाइन:** वैश्विक कैरियर और टेलीमेट्री डेटाबेस APK के भीतर ही शामिल है।

## कोर OS और SIM/eSIM सुरक्षा
Trash Removal कभी भी `/system` या `/vendor` को नहीं बदलता। दो-स्तरीय `CoreOsAllowlist` सभी **SIM / eSIM / SIM Toolkit (`com.android.stk*`, `com.hihonor.stk`, `eUICC`, `CarrierConfig`, IMS/VoLTE)** और आवश्यक सिस्टम सेवाओं को स्थायी रूप से सुरक्षित रखता है।

---

## चरण-दर-चरण उपयोग गाइड
1. **Trash Removal** APK इंस्टॉल करें और ऐप के अंदर आधिकारिक लिंक (Official Site / Google Play / GitHub) से **Shizuku** डाउनलोड करें।
2. फ़ोन में **Developer Options → Wireless Debugging** चालू करें और पेयरिंग कोड से **Shizuku** स्टार्ट करें।
   - **Xiaomi / Redmi / POCO:** *"USB Debugging (Security settings)"* भी चालू करें।
   - **Honor / Huawei:** *"Allow ADB debugging in charge only mode"* चालू करें ताकि USB हटाने पर Shizuku बंद न हो।
3. **Trash Removal** में वापस आकर Shizuku अनुमति दें और **Scan Device** दबाएँ।
4. किसी भी बदलाव से पहले 3 स्पष्ट विकल्प चुनें: **सभी अनुशंसित कचरा हटाएँ**, **अपनी पसंद से चुनें**, या **कुछ न हटाएँ**।
5. **Protected** टैब में **Persistence Watchdog** रीबूट/OTA अपडेट की निगरानी करता है और आप कभी भी एक, कुछ या सभी ऐप्स को **Undo & Restore** कर सकते हैं।

## अनुकूलता और बिल्ड
**Android 7.0 – 15+ (API 24–34+)** पर समर्थित।
```bash
git clone https://github.com/FreddyRamirez202/trash-removal.git
cd trash-removal
./gradlew testDebugUnitTest assembleDebug
```

## लाइसेंस
Copyright © 2026 FreddyRamirez202 और योगदानकर्ता। **GNU GPL v3.0 या बाद के संस्करण** के तहत लाइसेंस प्राप्त। देखें [LICENSE](../LICENSE) और [NOTICE](../NOTICE)।
