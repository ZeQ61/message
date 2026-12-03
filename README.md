<div align="center">

# 💬 ChatApp — Real-Time Messaging Platform

[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.4.5-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-18.2-61DAFB?style=for-the-badge&logo=react&logoColor=black)](https://reactjs.org/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Redis](https://img.shields.io/badge/Redis-7-DC382D?style=for-the-badge&logo=redis&logoColor=white)](https://redis.io/)
[![WebSocket](https://img.shields.io/badge/WebSocket-STOMP-010101?style=for-the-badge&logo=socketdotio&logoColor=white)](https://stomp-js.github.io/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white)](https://www.docker.com/)
[![JWT](https://img.shields.io/badge/JWT-Auth-000000?style=for-the-badge&logo=jsonwebtokens&logoColor=white)](https://jwt.io/)
[![License](https://img.shields.io/badge/License-MIT-yellow?style=for-the-badge)](LICENSE)

**A full-stack, real-time chat application built with Spring Boot and React featuring WebSocket communication, end-to-end encryption, group chats, friend management, media sharing, and admin panel.**

[Features](#-features) · [Tech Stack](#-tech-stack) · [Architecture](#-architecture) · [Screenshots](#-screenshots) · [Getting Started](#-getting-started) · [API Endpoints](#-api-endpoints)

</div>

---

## 📸 Screenshots

<details>
<summary><b>🌙 Dark Mode</b></summary>
<br>

| Login | Register |
|:---:|:---:|
| ![Login Dark](screenshots/login-dark.png) | ![Register Dark](screenshots/register-dark.png) |

| Dashboard & Chat List | Real-Time Messaging |
|:---:|:---:|
| ![Dashboard](screenshots/dashboard.png) | ![Chat Dark](screenshots/chat-dark.png) |

| Friends Management | Profile Page |
|:---:|:---:|
| ![Friends](screenshots/friends.png) | ![Profile](screenshots/profile.png) |

</details>

<details>
<summary><b>☀️ Light Mode</b></summary>
<br>

| Login | Register |
|:---:|:---:|
| ![Login Light](screenshots/login-light.png) | ![Register Light](screenshots/register-light.png) |

| Chat List | Real-Time Messaging |
|:---:|:---:|
| ![Chat List Light](screenshots/chat-list-light.png) | ![Chat Light](screenshots/chat-light.png) |

| Profile Edit |
|:---:|
| ![Profile Edit](screenshots/profile-edit.png) |

</details>

---

## ✨ Features

### 💬 Messaging
- **Real-time messaging** with WebSocket (STOMP protocol)
- **End-to-end message encryption** using AES-256
- **Typing indicators** — see when someone is typing
- **Online/Offline status** tracking in real-time
- **Message history** with persistent storage
- **Chat deletion** capability

### 👥 Social
- **Friend system** — send, accept, and manage friend requests
- **User search** — find users by username, name, or email
- **Group chats** — create groups, invite members, and manage roles
- **Group invitations** with accept/reject flow

### 📷 Media
- **Image & file sharing** in chats
- **Profile photo upload** with Cloudinary integration
- **Media preview** within chat messages

### 🔐 Security
- **JWT-based authentication** with token refresh
- **BCrypt password hashing**
- **AES-256 message encryption** at rest
- **Rate limiting** on WebSocket connections (Guava RateLimiter)
- **CORS configuration** for cross-origin security
- **Admin panel** with separate authentication

### 🎨 UI/UX
- **Dark / Light theme** toggle
- **Responsive design** — works on desktop & mobile
- **Smooth animations** with Framer Motion
- **Toast notifications** for real-time feedback
- **Modern UI** with Bootstrap 5 + custom SCSS

### ⚙️ Infrastructure
- **Redis** for session management & WebSocket message distribution
- **Docker Compose** for containerized deployment
- **Multi-stage Docker build** for optimized images
- **Scalable architecture** — Redis Pub/Sub enables horizontal scaling

---

## 🛠 Tech Stack

### Backend
| Technology | Purpose |
|:---|:---|
| **Spring Boot 3.4.5** | Application framework |
| **Spring Security** | Authentication & authorization |
| **Spring WebSocket** | Real-time bidirectional communication |
| **Spring Data JPA** | ORM & database operations |
| **Spring Session (Redis)** | Distributed session management |
| **PostgreSQL** | Primary relational database |
| **Redis 7** | Caching, session store & Pub/Sub messaging |
| **JWT (jjwt 0.11.5)** | Stateless token-based authentication |
| **Cloudinary** | Cloud-based media storage & delivery |
| **Guava** | Rate limiting & utilities |
| **Lombok** | Boilerplate reduction |
| **Hibernate Validator** | Bean validation |
| **Java 17** | Language runtime |

### Frontend
| Technology | Purpose |
|:---|:---|
| **React 18** | UI component library |
| **React Router v6** | Client-side routing |
| **Axios** | HTTP client |
| **STOMP.js** | WebSocket client (STOMP protocol) |
| **SockJS** | WebSocket fallback support |
| **Bootstrap 5** | CSS framework |
| **Framer Motion** | Animation library |
| **React Icons** | Icon library |
| **SASS/SCSS** | CSS preprocessor |

### DevOps
| Technology | Purpose |
|:---|:---|
| **Docker** | Containerization |
| **Docker Compose** | Multi-container orchestration |
| **Maven** | Build automation & dependency management |

---

## 🏗 Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                        CLIENT (React)                       │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌────────────┐  │
│  │  Auth    │  │  Chat    │  │  Groups  │  │  Profile   │  │
│  │  Pages   │  │  Pages   │  │  Pages   │  │  Pages     │  │
│  └────┬─────┘  └────┬─────┘  └────┬─────┘  └─────┬──────┘  │
│       │              │             │               │         │
│  ┌────┴──────────────┴─────────────┴───────────────┴──────┐  │
│  │              Services (Axios + STOMP.js)               │  │
│  └───────────────┬─────────────────────┬─────────────────┘  │
└──────────────────┼─────────────────────┼─────────────────────┘
                   │ REST API            │ WebSocket (STOMP)
                   ▼                     ▼
┌──────────────────────────────────────────────────────────────┐
│                    SERVER (Spring Boot)                       │
│  ┌──────────────┐  ┌──────────────┐  ┌────────────────────┐  │
│  │  Controllers │  │  WebSocket   │  │  Security Config   │  │
│  │  (REST API)  │  │  Handlers    │  │  (JWT + Filters)   │  │
│  └──────┬───────┘  └──────┬───────┘  └────────────────────┘  │
│         │                 │                                   │
│  ┌──────┴─────────────────┴──────────────────────────────┐   │
│  │                   Service Layer                        │   │
│  │  UserService │ ChatService │ GroupService │ MediaService│   │
│  │  FriendshipService │ EncryptionService │ JwtService    │   │
│  └──────┬────────────────────────────────────┬───────────┘   │
│         │                                    │               │
│  ┌──────┴───────┐                  ┌─────────┴────────┐      │
│  │  Repository  │                  │    Cloudinary     │      │
│  │  Layer (JPA) │                  │    (Media CDN)    │      │
│  └──────┬───────┘                  └──────────────────┘      │
└─────────┼────────────────────────────────────────────────────┘
          │
    ┌─────┴──────┐          ┌─────────────┐
    │ PostgreSQL │          │    Redis     │
    │  Database  │          │  (Sessions   │
    │            │          │  + Pub/Sub)  │
    └────────────┘          └─────────────┘
```

### Project Structure

```
message/
├── backend/                    # Spring Boot Backend
│   ├── src/main/java/com/example/chatapp/
│   │   ├── config/             # Security, WebSocket, Redis, CORS configs
│   │   ├── controller/         # REST API controllers
│   │   ├── dto/                # Data Transfer Objects
│   │   ├── exception/          # Custom exception handlers
│   │   ├── messaging/          # Redis messaging components
│   │   ├── model/              # JPA Entity models
│   │   ├── repository/         # Spring Data JPA repositories
│   │   ├── service/            # Business logic layer
│   │   ├── util/               # Utility classes
│   │   └── websocket/          # WebSocket handlers & controllers
│   ├── Dockerfile              # Multi-stage Docker build
│   └── pom.xml                 # Maven dependencies
│
├── frontend/                   # React Frontend
│   ├── src/
│   │   ├── components/         # Reusable UI components
│   │   │   ├── Layout.js       # App layout with sidebar
│   │   │   ├── MediaMessage.js # Media message renderer
│   │   │   ├── MediaUploader.js# File upload component
│   │   │   ├── ThemeToggle.js  # Dark/Light theme switcher
│   │   │   ├── Toast.js        # Notification toasts
│   │   │   └── TypingIndicator.js
│   │   ├── pages/              # Page components
│   │   │   ├── Login.js        # User login
│   │   │   ├── Register.js     # User registration
│   │   │   ├── Message.js      # Chat messaging
│   │   │   ├── Friends.js      # Friend management
│   │   │   ├── Groups.js       # Group management
│   │   │   ├── GroupChat.js    # Group messaging
│   │   │   ├── Profile.js      # User profile
│   │   │   ├── AdminPanel.js   # Admin dashboard
│   │   │   └── Home.js         # Landing page
│   │   ├── services/           # API & WebSocket services
│   │   ├── context/            # React Context providers
│   │   ├── config/             # App configuration
│   │   └── styles/             # SCSS stylesheets
│   └── package.json
│
├── docker-compose.yml          # Docker Compose orchestration
├── screenshots/                # Application screenshots
└── README.md
```

---

## 🚀 Getting Started

### Prerequisites

- **Java 17** or later
- **Node.js 18+** and npm
- **PostgreSQL 14+**
- **Redis 7+** (or use Docker)
- **Maven 3.8+**

### 1. Clone the Repository

```bash
git clone https://github.com/ZeQ61/message.git
cd message
```

### 2. Database Setup

Create a PostgreSQL database:

```sql
CREATE DATABASE message_db;
```

### 3. Redis Setup (Docker)

```bash
docker-compose up -d
```

This will start a Redis 7 instance on port `6379`.

### 4. Backend Configuration

Set `JWT_SECRET` in the backend process environment to a private random signing key of at least 32 bytes. Keep the existing private key across restarts. Installations using the old published fallback must set a new key and sign in again.

Set `ENCRYPTION_SECRET` in the backend process environment. For a new database, generate a private random secret. For an existing database, supply the exact value previously used to encrypt messages, including any whitespace. This also applies if the installation relied on the old default. Before deployment, verify that a previously stored message can be read on a protected database copy. Rotating this secret requires a separate migration of stored messages.

Update `backend/src/main/resources/application.properties`:

```properties
# PostgreSQL
spring.datasource.url=jdbc:postgresql://localhost:5432/message_db
spring.datasource.username=your_username
spring.datasource.password=your_password

# Cloudinary (get from https://cloudinary.com/console)
cloudinary.cloud_name=your_cloud_name
cloudinary.api_key=your_api_key
cloudinary.api_secret=your_api_secret

# Redis
spring.data.redis.host=localhost
spring.data.redis.port=6379
```

### 5. Start the Backend

```bash
cd backend
./mvnw spring-boot:run
```

The backend will start on `http://localhost:8081`

### 6. Start the Frontend

```bash
cd frontend
npm install
npm start
```

The frontend will start on `http://localhost:3000`

### 7. Docker Deployment (Alternative)

```bash
# Build and run everything
docker-compose up --build
```

---

## 📡 API Endpoints

### Authentication
| Method | Endpoint | Description |
|:---:|:---|:---|
| `POST` | `/api/auth/register` | Register a new user |
| `POST` | `/api/auth/login` | Login and receive JWT token |

### Users
| Method | Endpoint | Description |
|:---:|:---|:---|
| `GET` | `/api/users/profile` | Get current user profile |
| `PUT` | `/api/users/profile` | Update user profile |
| `GET` | `/api/users/search?query=` | Search users |
| `PUT` | `/api/users/profile-photo` | Upload profile photo |

### Chat
| Method | Endpoint | Description |
|:---:|:---|:---|
| `GET` | `/api/chat/conversations` | List all conversations |
| `GET` | `/api/chat/messages/{userId}` | Get messages with a user |
| `POST` | `/api/chat/send` | Send a message |
| `DELETE` | `/api/chat/{chatId}` | Delete a conversation |

### Friends
| Method | Endpoint | Description |
|:---:|:---|:---|
| `GET` | `/api/friends` | List all friends |
| `POST` | `/api/friends/request/{userId}` | Send friend request |
| `PUT` | `/api/friends/accept/{requestId}` | Accept friend request |
| `DELETE` | `/api/friends/{friendId}` | Remove a friend |

### Groups
| Method | Endpoint | Description |
|:---:|:---|:---|
| `POST` | `/api/groups` | Create a group |
| `GET` | `/api/groups` | List user's groups |
| `GET` | `/api/groups/{groupId}/members` | Group members can list members. Each entry contains `id`, `username`, and `profileImageUrl`. |
| `GET` | `/api/groups/{groupId}/admins` | Group members can list administrators. Each entry contains only `id`. |
| `POST` | `/api/groups/{groupId}/invite` | Invite user to group |
| `POST` | `/api/groups/{groupId}/messages` | Send group message |

### Media
| Method | Endpoint | Description |
|:---:|:---|:---|
| `POST` | `/api/media/upload` | Upload media file |
| `GET` | `/api/media/{mediaId}` | Get media file |

### WebSocket Endpoints
| Endpoint | Description |
|:---|:---|
| `/ws` | WebSocket connection endpoint |
| `/topic/messages/{userId}` | Subscribe to private messages |
| `/topic/group/{groupId}` | Subscribe to one group. The server checks group membership on subscription and before each delivery. |
| `/app/group.message.{groupId}` | Send a group message as a member. Clients publish through application destinations. |
| `/topic/status` | Subscribe to online status updates |
| `/topic/typing/{userId}` | Subscribe to typing indicators |

### Admin
| Method | Endpoint | Description |
|:---:|:---|:---|
| `POST` | `/admin/login` | Sign in with the existing admin username and password |
| `POST` | `/admin/register` | Create an admin from an authenticated admin session |
| `GET` | `/admin/users` | List users as an admin |
| `POST` | `/admin/fix-profile-images` | Repair missing or legacy profile image URLs as an admin. Returns the number of updated profiles in `updated`. |
| `DELETE` | `/admin/delete/{id}` | Delete a user as an admin |

**Upgrading existing installations.** Back up the database and check for duplicate admin usernames before applying the unique constraint. Resolve ambiguous accounts with their owners. Stop older backend instances before the upgrade because they still read the plaintext column. With the project's Hibernate schema update enabled, startup adds `admin.password_hash`, locks legacy rows and writes the BCrypt hash and clears `password` in one transaction. Passwords longer than 72 UTF-8 bytes use a SHA-256 prehash before BCrypt. Admins sign in again with their existing password. Check that no non-null legacy passwords remain before completing the rollout. Historical backups still require restricted access.

**Fresh installations.** An operator provisions the first admin through trusted database administration by setting a unique username, a BCrypt hash in `password_hash`, and a null `password` (use a password of at most 72 UTF-8 bytes for direct BCrypt provisioning). Further admins can be registered from the admin panel.

---

## 🔒 Security Features

| Feature | Implementation |
|:---|:---|
| **Authentication** | JWT tokens with configurable expiration |
| **Password Storage** | BCrypt hashing (Spring Security) |
| **Message Encryption** | AES-256 encryption at rest |
| **Rate Limiting** | Guava RateLimiter on WebSocket connections |
| **CORS** | Configurable cross-origin resource sharing |
| **Session Management** | Redis-backed distributed sessions |
| **Input Validation** | Hibernate Validator + Jakarta Validation |

---

## 🤝 Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

1. Fork the project
2. Create your feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

---

## 📄 License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.

---

<div align="center">

**Built with ❤️ using Spring Boot & React**

[![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?style=flat-square&logo=spring-boot&logoColor=white)](https://spring.io/projects/spring-boot)
[![React](https://img.shields.io/badge/React-61DAFB?style=flat-square&logo=react&logoColor=black)](https://reactjs.org/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=flat-square&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Redis](https://img.shields.io/badge/Redis-DC382D?style=flat-square&logo=redis&logoColor=white)](https://redis.io/)
[![Docker](https://img.shields.io/badge/Docker-2496ED?style=flat-square&logo=docker&logoColor=white)](https://www.docker.com/)

</div>
