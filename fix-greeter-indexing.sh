#!/bin/bash

echo "=== Greeter Navigation Fix ==="
echo ""
echo "Problem: Files in src/test/resources/ are not indexed"
echo "Solution: Mark directory as source root"
echo ""

echo "Current file locations:"
find src/test/resources/test -name "greeter*" -type f

echo ""
echo "To fix in IntelliJ:"
echo "1. File > Project Structure > Modules"
echo "2. Find 'src/test/resources/test' in tree"
echo "3. Click toolbar button 'Mark as: Sources' (or right-click > Mark Directory as > Sources)"
echo "4. Click Apply"
echo "5. File > Invalidate Caches > Invalidate and Restart"
echo ""
echo "After restart, check if indexed:"
echo "  grep 'GreeterService' ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | tail -10"
echo ""
echo "Should see:"
echo "  Found server method: test.api.GreeterService.SayHello"
echo "  Found server method: test.api.GreeterService.SayGoodbye"
