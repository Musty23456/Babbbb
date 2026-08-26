# Gane Fuska

Android app (Kotlin + CameraX + ML Kit + TensorFlow Lite) mai gane fuska.

## Yadda yake aiki
1. Bude camera, danna "Gano Fuska".
2. App din yana amfani da ML Kit domin nemo fuska a hoto.
3. Yana amfani da model din mobilefacenet.tflite domin samar da "embedding"
   (jerin lambobi da ke wakiltar fasalin fuskar).
4. Yana kwatanta embedding din da fuskokin da aka riga aka ajiye a na'ura.
   - Idan an gane - zai fadi sunan da murya (Text-to-Speech) kuma ya nuna a screen.
   - Idan ba a gane ba - zai tambaya sunan mutumin, sannan ya ajiye domin nan gaba.
5. Duk bayanan ana ajiye su a cikin na'ura kawai (babu server, babu cloud).

## Muhimmin bayani (LIMITATIONS)
- Wannan app na koyo/misali ne (demo/educational), ba a ba da shawarar amfani da
  shi don tsaro mai muhimmanci (security-critical) kamar bude kofa ko banki, domin
  daidaiton gane fuska (accuracy) na iya kuskure musamman a haske mara kyau ko
  kusurwoyin fuska daban-daban.
- TTS (murya) na iya rashin fadin Hausa daidai domin ba dukkan na'urori ke da
  goyon bayan murya na Hausa ba - zai iya amfani da lafazin Turanci/default.
- Ana bukatar izinin CAMERA domin app din ya yi aiki.

## Gina APK
Push zuwa `main`, ko a tafiyar da workflow da hannu daga Actions tab.
Workflow din zai sauke model din mobilefacenet.tflite kai tsaye sannan ya gina APK.
Za a sami APK a matsayin artifact mai suna `gane-fuska-debug-apk`.
