# ⚡ vChatbot Client (Kotlin Multiplatform)

A state-of-the-art Kotlin Multiplatform (KMP) client application targeting **Android, iOS, and Web (JS/Wasm)**. Featuring a gorgeous, glassmorphic dark-themed responsive dashboard that interfaces with a local Spring Boot RAG (Retrieval-Augmented Generation) server.

---

## 🚀 Key Features

1. **Adaptive & Responsive Dashboard**:
   - **Wide Viewports (Web, Desktop, Tablets)**: Displays a premium side-by-side layout with a persistent sidebar (Session Manager, Connection Status, Server configurations) and a dual-tab workspace (Chat and Knowledge Base).
   - **Narrow Viewports (Mobile)**: Automatically transforms into a focused single-column view with a toggleable overlay sidebar drawer, optimized for touch interaction.
2. **Interactive RAG Chat Flow**:
   - Query the backend LLM through conversational session-based RAG.
   - Beautiful speech bubbles (Cyan/Blue gradients for User, sleek grey glassmorphism for Assistant).
   - Expandable retrieved document chunks visible directly within assistant replies to inspect source context.
3. **Database Knowledge Ingestion**:
   - A direct, visual form to ingest documents (Title, Content) to the vector store.
   - An interactive database segment inspector showing all ingested chunks currently stored.
4. **Session History Manager**:
   - Persistent active sessions with real-time history fetching.
   - Instant single-tap clearing/deletion of session history (sending HTTP `DELETE` to the backend).

---

## 🛠️ Tech Stack & Client Architecture

- **UI Framework**: Jetpack Compose Multiplatform (Material 3)
- **Networking**: Ktor Client (`core`, `okhttp` for Android, `darwin` for iOS, `js` for Web)
- **Serialization**: Kotlinx Serialization JSON
- **Layouts**: Responsive container detection via `BoxWithConstraints` and `AnimatedVisibility`
- **Color Scheme**: Cyber Slate midnight theme (`#0B0F19`) with glowing Neon Cyan (`#00F5D4`) & Blue (`#00BBF9`) accents

---

## 🔌 API Integrations

The client is pre-wired to connect to your local backend server running on `http://localhost:8080` (fully configurable in real-time within the app sidebar!):

### 📂 1. Ingest Knowledge Document
- **Endpoint**: `POST /api/knowledge/ingest`
- **Action**: Uploads document titles and content text directly to index them in the RAG pipeline.

### 📱 2. Query Chatbot
- **Endpoint**: `POST /api/chat`
- **Action**: Sends a message under an active `sessionId` to query the LLM with context retrieval.

### 📂 3. Inspect Stored Document Chunks
- **Endpoint**: `GET /api/knowledge/chunks`
- **Action**: Lists all database chunk segments, supporting expandable detail view.

### 📱 4. Get Session History
- **Endpoint**: `GET /api/chat/history?sessionId=...`
- **Action**: Chronologically rebuilds active chat sessions from the backend storage.

### 📱 5. Delete Session History
- **Endpoint**: `DELETE /api/chat/history?sessionId=...`
- **Action**: Completely purges session logs for the designated session ID.

---

## 🏗️ How to Run & Verify

Make sure your backend server is up and running on port `8080` (or update the Base URL field in the client sidebar).

### 🌐 Web Target (WasmJs)
Wasm is the recommended high-performance target for modern browsers:
```bash
./gradlew :webApp:wasmJsBrowserDevelopmentRun
```
*Your browser will launch, serving the beautiful adaptive client.*

### 📱 Android Target
Compile and launch on your connected device or emulator:
```bash
./gradlew :androidApp:installDebug
```
*Note: If running on a physical Android device or emulator, update the **Base URL** in the sidebar settings to your host PC's local IP address (e.g., `http://10.0.2.2:8080` or `http://192.168.x.x:8080`) instead of `localhost`.*

### 🍏 iOS Target
Open the `iosApp/iosApp.xcodeproj` in Xcode and compile directly to simulator or physical device.

---

## 📂 Project Structure

- [/shared/src/commonMain/kotlin/com/ganesh/chatbot/App.kt](file:///Users/varun/AndroidStudioProjects/chatbot/shared/src/commonMain/kotlin/com/ganesh/chatbot/App.kt): The complete adaptive Compose Multiplatform application shell, theme definitions, and tab navigation controllers.
- [/shared/src/commonMain/kotlin/com/ganesh/chatbot/ChatbotService.kt](file:///Users/varun/AndroidStudioProjects/chatbot/shared/src/commonMain/kotlin/com/ganesh/chatbot/ChatbotService.kt): The core API communication layer written with Ktor Client.
- [/shared/build.gradle.kts](file:///Users/varun/AndroidStudioProjects/chatbot/shared/build.gradle.kts): Ktor Multiplatform engines and Kotlinx Serialization gradle configuration.