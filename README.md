# nav-api
## Dependencies
- IDEA Ultimate 2025.3 and above.
- Plugins:
  - [Protocol Buffers](https://plugins.jetbrains.com/plugin/14004-protocol-buffers)
  - [Go](https://plugins.jetbrains.com/plugin/9568-go)
  - [PHP](https://plugins.jetbrains.com/plugin/6610-php)

## Proto
### Description
This IDEA plugin provides navigation between:
- `.proto`
  - Services RPC methods.
  - Messages and fields.
- Code:
  - Servers implementing RPC services and methods (`.go`)
  - Clients calling RPC methods (`.go`, `.php`)
  - Messages and fields usages (`.go`, `.php`)

### Implementation details
- While indexing the project, the plugin scans for:
  - `.proto` files to extract services, methods, messages, and fields (using Protocol Buffers plugin API).
  - Go files to find server implementations and client calls.
  - PHP files to find client calls.
  - It builds an internal mapping of these relationships.
- When the user invokes "Go to Declaration" on a service/method/message/field in a `.proto` file, the plugin looks up the mapping to find the corresponding server implementations and client calls, and navigates to those locations.
- Conversely, when invoked on a server implementation or client call, it navigates back to the relevant `.proto` definition.
- User can choose from multiple navigation targets if applicable. They are explicitly shown in a popup. Popup contains info about language and file path of each target.
