# Plugin Debugging Guide

## Problem: Slow Indexing and Navigation Not Working

The plugin indexes all `.proto`, `.go`, and `.php` files in your project, which can be slow for large projects.

## How to Debug

### 1. Enable Plugin Logging

Add these lines to your IntelliJ IDEA VM options or create a custom log configuration:

**Option A: Via Help > Diagnostic Tools > Debug Log Settings**
Add these lines:
```
#ru.payday.navapi:trace
ru.payday.navapi.index:debug
```

**Option B: Edit `idea.vmoptions`** (Help > Edit Custom VM Options)
Add:
```
-Dru.payday.navapi.debug=true
```

### 2. View Index Statistics

1. Go to `Help > Diagnostic Tools > Index Diagnostics`
2. Look for these indexes:
   - `ru.payday.navapi.proto.elements`
   - `ru.payday.navapi.go.server`
   - `ru.payday.navapi.go.client`
   - `ru.payday.navapi.php.client`
3. Check the number of indexed files and time taken

### 3. Test Navigation Manually

1. Open a `.proto` file with a service definition
2. Look for gutter icons (small icons on the left margin)
3. Try Ctrl+Click (Cmd+Click on Mac) on:
   - Service name
   - Method name
   - Message name

### 4. Check Plugin Logs

View logs at: `Help > Show Log in Finder/Explorer`

Look for entries containing:
- `ru.payday.navapi`
- Index warnings or errors
- PSI tree issues

## Common Issues

### Issue 1: No Gutter Icons Appear
**Possible causes:**
- Index not complete (wait for indexing to finish)
- Pattern matching fails (Go receiver type doesn't end with "Server")
- File not in project scope

**Debug:**
- Check if indexing finished in status bar
- Verify your Go server structs follow naming: `*SomethingServer`
- Check proto package matches Go package expectations

### Issue 2: Navigation Goes to Wrong Location
**Possible causes:**
- Multiple implementations with same name
- Index cache is stale

**Fix:**
- `File > Invalidate Caches > Invalidate and Restart`

### Issue 3: Slow Indexing
**Possible causes:**
- Too many files being indexed
- Complex PSI tree traversal
- Large proto files

**Solutions:**
1. Exclude directories from indexing:
   - `File > Project Structure > Modules`
   - Mark `vendor/`, `node_modules/` as Excluded

2. Optimize InputFilter (see below)

## Performance Optimization

### Add Smarter File Filtering

The current indexes scan ALL files. You can optimize by:

1. **Limit to specific directories** - Only index files in `internal/`, `api/`, etc.
2. **Add content checks** - Only index files containing gRPC keywords
3. **Cache negative results** - Remember files that don't contain relevant code

### Monitor Index Performance

Use IntelliJ's built-in profiler:
```
Help > Diagnostic Tools > Activity Monitor
```
Look for:
- "Indexing" activity
- CPU usage during indexing
- Suspected hangs

## Quick Tests

### Test 1: Verify Proto Index Works
```bash
# Create a simple test.proto file
cat > test.proto << 'EOF'
syntax = "proto3";
package test;

service TestService {
  rpc TestMethod(Request) returns (Response);
}

message Request {}
message Response {}
EOF
```

Open in IDE and check if it gets indexed.

### Test 2: Verify Go Server Index Works
```go
// Create test_server.go
package main

type TestServiceServer struct{}

func (s *TestServiceServer) TestMethod(ctx context.Context, req *Request) (*Response, error) {
    return &Response{}, nil
}
```

Open in IDE and check if navigation from proto to Go works.

### Test 3: Check Index Contents Directly
1. `Help > Diagnostic Tools > Index Diagnostics`
2. Find `ru.payday.navapi.proto.elements`
3. Click "Dump" to see what's indexed

## Advanced Debugging: Add Logging to Code

To add detailed logging, modify the index classes:

```java
import com.intellij.openapi.diagnostic.Logger;

public class ProtoElementsIndex extends FileBasedIndexExtension<String, ProtoElement> {
    private static final Logger LOG = Logger.getInstance(ProtoElementsIndex.class);
    
    @NotNull
    @Override
    public DataIndexer<String, ProtoElement, FileContent> getIndexer() {
        return fileContent -> {
            LOG.debug("Indexing proto file: " + fileContent.getFileName());
            Map<String, ProtoElement> result = new HashMap<>();
            // ... rest of code
            LOG.debug("Indexed " + result.size() + " elements from " + fileContent.getFileName());
            return result;
        };
    }
}
```

Rebuild and reinstall the plugin to see detailed logs.

## Still Not Working?

Check:
1. Required plugins are installed and enabled:
   - Protocol Buffers
   - Go
   - PHP
2. Project SDK is configured correctly
3. Source roots are marked correctly in Project Structure
4. Proto/Go/PHP files are recognized by IDE (not treated as plain text)

## Report an Issue

If you need to report a bug, collect:
1. `idea.log` file
2. Index diagnostics dump
3. Sample proto/go/php files that don't work
4. IntelliJ version and OS
5. Project structure (directory layout)
