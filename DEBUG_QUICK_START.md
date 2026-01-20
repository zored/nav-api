# Quick Debugging Steps

## Install Updated Plugin (v3) - CRITICAL FIX

The plugin has been updated with:
- ✅ **CRITICAL**: Fixed "Indexing process should not rely on non-indexed file data" error
- ✅ Debug logging
- ✅ Optimized file filters (skip test files, vendor/, /gen/, /generated/)
- ✅ Performance improvements

### Installation
```bash
cd /Users/r.akhmerov/IdeaProjects/nav-api
./gradlew buildPlugin --no-daemon
```

Plugin location: `build/distributions/nav-api-1.0-SNAPSHOT.zip`

Install in IDE:
1. `File > Settings > Plugins`
2. ⚙️ > `Install Plugin from Disk...`
3. Select `nav-api-1.0-SNAPSHOT.zip`
4. Restart
5. **Important**: `File > Invalidate Caches > Invalidate and Restart`

## Enable Logging

`Help > Diagnostic Tools > Debug Log Settings`

Add:
```
ru.payday.navapi.index:debug
```

## Verify Fix Applied

After installing and re-indexing, check that the critical error is gone:

```bash
grep "Indexing process should not rely" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log
```

Should show no NEW errors (old ones from before the fix may still be visible).

## View Logs

`Help > Show Log in Finder/Explorer`

Search for:
- "Indexing proto file"
- "Indexed N proto elements"
- "Found server method"
- "Scanning Go file for server"

## Check Index Status

`Help > Diagnostic Tools > Index Diagnostics`

Look for:
- `ru.payday.navapi.proto.elements` - Proto services/methods/messages
- `ru.payday.navapi.go.server` - Go server implementations
- `ru.payday.navapi.go.client` - Go client calls
- `ru.payday.navapi.php.client` - PHP client calls

Note the number of indexed files and time taken.

## Test Navigation

1. Open a `.proto` file with a service definition
2. Look for gutter icons (📍) next to:
   - Service names
   - Method names
   - Message names
3. Click icon or Ctrl+Click (Cmd+Click) on name
4. Should navigate to implementation

## If Still Slow

### Exclude More Directories
`File > Project Structure > Modules`

Mark as Excluded:
- `vendor/`
- `node_modules/`
- `build/`
- `.git/`
- Any large dependency directories

### Check What's Being Indexed
Look in logs for file paths. If you see:
- `/vendor/...` - Vendor not excluded properly
- `_test.go` - Test files being indexed (bug?)
- `/testdata/...` - Test data being indexed (bug?)

Report these with file paths.

## Expected Log Output

Good example:
```
Indexing proto file: user_service.proto
Indexed 15 proto elements from user_service.proto
Scanning Go file for server implementations: user_server.go
Found server method: UserService.GetUser in user_server.go
Found server method: UserService.CreateUser in user_server.go
Indexed 2 server methods from user_server.go
```

## Performance Targets

For a typical microservice project:
- Proto indexing: < 1 second
- Go indexing: < 5 seconds
- PHP indexing: < 5 seconds
- Total: < 15 seconds

If much slower, something is wrong - check logs.

## Common Patterns

### Your Go Server Should Look Like:
```go
type UserServiceServer struct {
    // ...
}

func (s *UserServiceServer) GetUser(ctx context.Context, req *GetUserRequest) (*GetUserResponse, error) {
    // ...
}
```

Note: Struct name MUST end with "Server"

### Your Proto Should Look Like:
```protobuf
service UserService {
  rpc GetUser(GetUserRequest) returns (GetUserResponse);
}
```

The plugin matches:
- Service name: `UserService`
- Method name: `GetUser`
- Creates key: `UserService.GetUser`

## Quick Test Commands

```bash
# Rebuild plugin
./gradlew buildPlugin --no-daemon

# Check build output
ls -lh build/distributions/

# View recent changes
git diff src/main/java/ru/payday/navapi/index/
```

## Need More Help?

See detailed guides:
- `INDEXING_FIX.md` - Critical fix for indexing errors (READ THIS FIRST!)
- `DEBUGGING_GUIDE.md` - Comprehensive debugging
- `PERFORMANCE_UPDATE.md` - What changed and why
- `DEVELOPER_GUIDE.md` - Plugin architecture
