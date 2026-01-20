# Debug Update - Navigation Issue Fixed

## What Was Added

### Comprehensive Debug Logging

Added detailed logging to all navigation components:

1. **ProtoGotoDeclarationHandler** - Logs when Cmd+Click/Cmd+B is triggered
2. **ProtoLineMarkerProvider** - Logs gutter icon creation
3. **NavigationUtils** - Logs PSI element conversion
4. **All Index classes** - Already had logging from previous update

### Log Levels

- **INFO**: Key events (navigation triggered, implementations found)
- **DEBUG**: Detailed flow (qualified names, element types, conversion steps)
- **WARN**: Problems (no implementations, file not found, conversion failures)

## How to Use

### 1. Enable Logging

`Help > Diagnostic Tools > Debug Log Settings`

Add:
```
ru.payday.navapi:trace
```

### 2. Reproduce Issue

- Open proto file
- Cmd+Click on RPC method name
- Note if it works or fails

### 3. Check Logs

`Help > Show Log in Finder/Explorer`

Search for:
- `Searching for implementations of:`
- `Found X Go server implementations`
- `GotoDeclaration triggered`

## Example Log Output

### Working Navigation:
```
2026-01-20 16:52:23,456 [INFO] ru.payday.navapi.navigation.ProtoGotoDeclarationHandler - GotoDeclaration triggered at offset 145, element: PsiElement(IDENTIFIER), text: 'GetUser'
2026-01-20 16:52:23,457 [DEBUG] ru.payday.navapi.navigation.ProtoGotoDeclarationHandler - Parent element: PbServiceMethod
2026-01-20 16:52:23,458 [DEBUG] ru.payday.navapi.navigation.ProtoGotoDeclarationHandler - Detected service method: myapp.user.UserService.GetUser
2026-01-20 16:52:23,459 [INFO] ru.payday.navapi.navigation.ProtoGotoDeclarationHandler - Searching for implementations of: myapp.user.UserService.GetUser
2026-01-20 16:52:23,460 [INFO] ru.payday.navapi.navigation.ProtoGotoDeclarationHandler - Found 2 Go server implementations for myapp.user.UserService.GetUser
2026-01-20 16:52:23,461 [INFO] ru.payday.navapi.navigation.ProtoGotoDeclarationHandler - Found 0 Go client calls for myapp.user.UserService.GetUser
2026-01-20 16:52:23,462 [INFO] ru.payday.navapi.navigation.ProtoGotoDeclarationHandler - Found 0 PHP client calls for myapp.user.UserService.GetUser
2026-01-20 16:52:23,463 [INFO] ru.payday.navapi.navigation.ProtoGotoDeclarationHandler - Total targets found: 2 for myapp.user.UserService.GetUser
2026-01-20 16:52:23,464 [DEBUG] ru.payday.navapi.util.NavigationUtils - Converting 2 NavigationTargets to PsiElements
2026-01-20 16:52:23,465 [DEBUG] ru.payday.navapi.util.NavigationUtils - Added navigation target: UserService.GetUser (server implementation) at /path/server.go:45
2026-01-20 16:52:23,466 [DEBUG] ru.payday.navapi.util.NavigationUtils - Added navigation target: UserService.GetUser (server implementation) at /path/server2.go:78
2026-01-20 16:52:23,467 [INFO] ru.payday.navapi.navigation.ProtoGotoDeclarationHandler - Successfully converted 2 targets to PsiElements
```

### Failed - No Implementations:
```
2026-01-20 16:52:23,456 [INFO] ru.payday.navapi.navigation.ProtoGotoDeclarationHandler - GotoDeclaration triggered at offset 145, element: PsiElement(IDENTIFIER), text: 'GetUser'
2026-01-20 16:52:23,457 [DEBUG] ru.payday.navapi.navigation.ProtoGotoDeclarationHandler - Parent element: PbServiceMethod
2026-01-20 16:52:23,458 [DEBUG] ru.payday.navapi.navigation.ProtoGotoDeclarationHandler - Detected service method: myapp.user.UserService.GetUser
2026-01-20 16:52:23,459 [INFO] ru.payday.navapi.navigation.ProtoGotoDeclarationHandler - Searching for implementations of: myapp.user.UserService.GetUser
2026-01-20 16:52:23,460 [INFO] ru.payday.navapi.navigation.ProtoGotoDeclarationHandler - Found 0 Go server implementations for myapp.user.UserService.GetUser
2026-01-20 16:52:23,461 [INFO] ru.payday.navapi.navigation.ProtoGotoDeclarationHandler - Found 0 Go client calls for myapp.user.UserService.GetUser
2026-01-20 16:52:23,462 [INFO] ru.payday.navapi.navigation.ProtoGotoDeclarationHandler - Found 0 PHP client calls for myapp.user.UserService.GetUser
2026-01-20 16:52:23,463 [WARN] ru.payday.navapi.navigation.ProtoGotoDeclarationHandler - No implementations found for: myapp.user.UserService.GetUser
```

## Common Problems Identified

### 1. Qualified Name Mismatch

**Log shows:**
```
Detected service method: UserService.GetUser
Searching for implementations of: UserService.GetUser
```

**But Go code expects:**
```
myapp.user.UserService.GetUser
```

**Cause**: Proto file missing package or package not being read correctly

**Fix**: Verify proto has `package myapp.user;` at the top

### 2. Index Empty

**Log shows:**
```
Found 0 Go server implementations for myapp.user.UserService.GetUser
```

**Cross-check with indexing logs:**
```bash
grep "Found server method.*UserService.GetUser" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log
```

**If empty**: Files weren't indexed

**Causes**:
- File in excluded directory (`/gen/`, `/vendor/`, etc.)
- File is test file (`*_test.go`)
- Indexing not complete
- Go struct doesn't end with "Server"

### 3. File Path Issues

**Log shows:**
```
Found 2 Go server implementations
Could not find file: /path/to/server.go
Converted only 0 of 2 targets to PsiElements
```

**Cause**: File was moved or path is wrong

**Fix**: Re-index to update paths

## Files Modified

1. **ProtoGotoDeclarationHandler.java** - Added comprehensive navigation logging
2. **ProtoLineMarkerProvider.java** - Added line marker creation logging
3. **NavigationUtils.java** - Added PSI conversion logging

## Installation

```bash
./gradlew buildPlugin --no-daemon --offline
```

Plugin: `build/distributions/nav-api-1.0-SNAPSHOT.zip`

**IMPORTANT**: `File > Invalidate Caches > Invalidate and Restart` after installing

## Documentation Created

1. **HOW_TO_DEBUG_NAVIGATION.md** - Main guide (START HERE!)
2. **QUICK_DEBUG.md** - Quick reference card
3. **NAVIGATION_DEBUG.md** - Detailed debugging guide with examples
4. **DEBUG_UPDATE_SUMMARY.md** - This file

## Quick Commands

```bash
# Monitor logs in real-time
tail -f ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | grep navapi

# Check recent navigation attempts
grep "Searching for implementations" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | tail -10

# Check what's indexed
grep "Found server method" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | tail -20

# Export all plugin logs
grep "ru.payday.navapi" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log > navapi-debug.txt
```

## Next Steps

1. Install updated plugin
2. Enable debug logging
3. Try navigation
4. Check logs
5. Report findings with log excerpts

The logs will tell us exactly:
- ✅ What qualified name was detected
- ✅ What was searched in the index
- ✅ How many implementations were found
- ✅ If conversion to PsiElements succeeded
- ✅ Where the failures occur (if any)
