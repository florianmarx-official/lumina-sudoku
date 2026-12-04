# Release Signing Guide for Lumina Sudoku

## Step 1: Generate a Keystore (one time only)

### Recommended way (Android Studio):
1. Open the project in Android Studio
2. Go to **Build → Generate Signed Bundle / APK**
3. Choose **APK** → Next
4. Click **Create new...**
5. Choose a location inside the keystore/ folder, e.g.:
   keystore/lumina-release.jks
6. Fill in the details:
   - Key store password
   - Key alias (e.g. lumina-key)
   - Key password
7. Finish the wizard (you can cancel the actual build)

### Alternative: Using keytool (command line)
Run this command from the project root:

`ash
keytool -genkey -v -keystore keystore/lumina-release.jks -alias lumina-key -keyalg RSA -keysize 2048 -validity 10000
`

## Step 2: Fill in keystore.properties

Open the file keystore.properties and replace the placeholders:

`properties
storeFile=keystore/lumina-release.jks
storePassword=YourStrongStorePassword123
keyAlias=lumina-key
keyPassword=YourStrongKeyPassword123
`

**Never commit keystore.properties or the .jks file to Git!**

## Step 3: Build Signed Release APK

### In Android Studio:
- Build → Generate Signed Bundle / APK → APK → Choose the release variant

### Using Gradle (after wrapper is set up):
`ash
.\gradlew assembleRelease
`

The signed APK will be created at:
pp\build\outputs\apk\release\app-release.apk

## Notes
- The first time you build release, Gradle will use the signing config defined in pp/build.gradle.kts.
- Make sure you back up your .jks file and passwords safely.
- For CI/CD (GitHub Actions, etc.), use encrypted secrets instead of keystore.properties.
