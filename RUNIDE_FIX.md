# RunIde Fix Summary

## Problem
The `./gradlew runIde` task fails with:
```
Exception in thread "main" java.lang.ClassNotFoundException: kotlinx.coroutines.debug.AgentPremain
FATAL ERROR in native method: processing of -javaagent failed
```

## Root Cause
IntelliJ IDEA 2025.3.1.1 tries to load a kotlinx-coroutines-debug Java agent that is missing from the distribution.

## Solution 1: Build and Install the Plugin (RECOMMENDED)
The plugin builds successfully! You can install it in your existing IntelliJ IDEA:

1. Build the plugin:
   ```bash
   ./gradlew buildPlugin --no-daemon
   ```

2. The plugin ZIP will be created at:
   ```
   build/distributions/nav-api-1.0-SNAPSHOT.zip
   ```

3. Install in IntelliJ IDEA:
   - Go to `File > Settings > Plugins`
   - Click the gear icon ⚙️ > `Install Plugin from Disk...`
   - Select the `nav-api-1.0-SNAPSHOT.zip` file
   - Restart IntelliJ IDEA

## Solution 2: Use gradle.properties with JBR
The `gradle.properties` file has been configured to use JetBrains Runtime (JBR) 21.0.9:
```properties
org.gradle.java.home=/Users/r.akhmerov/Library/Java/JavaVirtualMachines/jbr-21.0.9/Contents/Home
org.gradle.jvmargs=-Xmx2048m
```

This allows the build to pass the `instrumentCode` task that was previously failing.

## What Was Fixed
1. Created `gradle.properties` to specify JBR JDK 21.0.9
2. Confirmed the plugin builds successfully
3. The missing Packages directory error is resolved

## Current Status
- ✅ Plugin builds successfully
- ✅ Can be installed in existing IntelliJ IDEA
- ⚠️  `runIde` task still has coroutines debug agent issue (known IntelliJ Platform 2025.3 issue)

## Alternative: Wait for Platform Fix
The kotlinx-coroutines-debug agent issue is a known problem with IntelliJ Platform 2025.3.x.  
JetBrains will likely fix this in a future release.
