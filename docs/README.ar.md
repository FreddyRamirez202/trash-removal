<div align="center" dir="rtl">

# Trash Removal

**تطبيق Android مفتوح المصدر ومجاني 100% وغير ربحي لإزالة تطبيقات شركات الاتصالات والتتبع (Telemetry)**

[![Android CI](https://github.com/FreddyRamirez202/trash-removal/actions/workflows/ci.yml/badge.svg)](https://github.com/FreddyRamirez202/trash-removal/actions/workflows/ci.yml)
[![الرخصة: GPL v3](https://img.shields.io/badge/License-GPLv3-emerald.svg)](../LICENSE)
[![Android API](https://img.shields.io/badge/Android-7.0%20إلى%2015%2B%20(API%2024--34)-blue.svg)](#التوافق)
[![صفر تتبع](https://img.shields.io/badge/إذن%20INTERNET-لا%20يوجد-brightgreen.svg)](#ضمان-الخصوصية)

**اقرأ بلغات أخرى:**  
[English](../README.md) | [Español](README.es.md) | [中文 (简体)](README.zh.md) | [हिन्दी](README.hi.md) | **العربية**

</div>

<div dir="rtl">

---

## الهدف
يمكّن تطبيق **Trash Removal** أي مستخدم Android حول العالم من فحص وإزالة أو تجميد أو استعادة تطبيقات شركات الاتصالات غير المرغوب فيها، ومثبّتات التطبيقات الصامتة (*Digital Turbine / DT Ignite*، *ironSource Aura / AppCloud*، *Meta App Installer*)، وخدمات التتبع والإعلانات غير الضرورية — **بدون روت وبدون المساس بنظام التشغيل الأساسي**.

## الرسالة
جعل خصوصية الهاتف ونظافته متاحة للجميع عبر تطبيق واحد شفاف وسهل الاستخدام، **مجاني 100% وغير ربحي** ومفتوح المصدر، يحترم موافقة المستخدم ولا يجمع أي بيانات إطلاقاً.

## الرؤية
عالم تكون فيه الهواتف الذكية ملكاً لأصحابها وحدهم — خالية من التتبع الخفي والتطبيقات المفروضة من شركات الاتصالات — مع الحفاظ الكامل على استقرار النظام وشريحة SIM/eSIM والمكالمات والأمان.

---

## ضمان الخصوصية (مجاني 100% وغير ربحي وصفر تتبع)
- **بدون إذن `INTERNET`:** يتم التحقق تلقائياً في كل تشغيل لـ GitHub Actions CI عبر `aapt2 dump permissions`.
- **بدون إعلانات أو متعقبات:** مفتوح المصدر بالكامل بموجب رخصة **GNU GPL v3.0** (Copyright © 2026).
- **يعمل دون اتصال بالإنترنت:** قاعدة بيانات شركات الاتصالات العالمية مدمجة داخل ملف APK.

## حماية نظام التشغيل وشريحة SIM/eSIM
لا يعدّل التطبيق أبداً أقسام `/system` أو `/vendor`. وتقوم قائمة الحماية المزدوجة `CoreOsAllowlist` بحظر إزالة أي حزمة متعلقة بـ **SIM / eSIM / SIM Toolkit (`com.android.stk*`، `com.hihonor.stk`، `eUICC`، `CarrierConfig`، IMS/VoLTE)** أو مكونات النظام الأساسية لضمان عدم تضرر الشريحة أو الشبكة أبداً.

---

## دليل الاستخدام خطوة بخطوة
1. ثبّت **Trash Removal** ثم حمّل **Shizuku** من أحد الروابط الرسمية داخل التطبيق (الموقع الرسمي / Google Play / GitHub).
2. فعّل **خيارات المطور → تصحيح الأخطاء اللاسلكي** وشغّل **Shizuku** عبر رمز الاقتران.
   - **Xiaomi / Redmi / POCO:** فعّل أيضاً *"تصحيح أخطاء USB (إعدادات الأمان)"*.
   - **Honor / Huawei:** فعّل *"السماح بتصحيح أخطاء ADB في وضع الشحن فقط"* حتى لا يتوقف Shizuku عند فصل الكابل.
3. عُد إلى **Trash Removal** وامنح إذن Shizuku ثم اضغط **فحص الجهاز**.
4. قبل أي إجراء، اختر بوضوح بين: **إزالة جميع التطبيقات الموصى بها**، أو **تخصيص ما تريد الاحتفاظ به**، أو **عدم إزالة أي شيء**.
5. يراقب **حارس الاستمرارية (Watchdog)** إعادة التشغيل والتحديثات، ويمكنك التراجع واستعادة تطبيق واحد أو عدة تطبيقات أو الكل في أي وقت من تبويب **المحميّة**.

## التوافق والبناء من المصدر
يدعم **Android 7.0 – 15+ (API 24–34+)**.

</div>

```bash
git clone https://github.com/FreddyRamirez202/trash-removal.git
cd trash-removal
./gradlew testDebugUnitTest assembleDebug
```

<div dir="rtl">

## الرخصة
Copyright © 2026 FreddyRamirez202 والمساهمون. مرخّص بموجب **GNU GPL v3.0 أو أحدث**. راجع [LICENSE](../LICENSE) و[NOTICE](../NOTICE).

</div>
