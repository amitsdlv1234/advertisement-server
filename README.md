#  Upyog Advertisement Service - Local Setup Guide (Linux)

This repository provides steps to run the **Advertisement Service** along with required dependencies in a **fully local Linux environment**.

---

##  Prerequisites

Install the following:

* Java 11 (Recommended)
* Maven 3.8+
* PostgreSQL
* Apache Kafka (with Zookeeper)
* Git

---

## ⚙️ Install Required Tools

### 1️⃣ Install Java 11

```bash
sudo apt update
sudo apt install openjdk-11-jdk -y
```

Verify:

```bash
java -version
```

---

### 2️⃣ Install Maven

```bash
sudo apt install maven -y
```

Verify:

```bash
mvn -version
```

---

### 3️⃣ Install PostgreSQL

```bash
sudo apt install postgresql postgresql-contrib -y
```

Start service:

```bash
sudo systemctl start postgresql
sudo systemctl enable postgresql
```

---

## 🗄️ Database Setup

```bash
sudo -u postgres psql
```

Run:

```sql
ALTER USER postgres WITH PASSWORD 'postgres';
CREATE DATABASE postgres;
```

---

## 🧵 Kafka Setup

### Download Kafka

```bash
wget https://downloads.apache.org/kafka/3.6.1/kafka_2.13-3.6.1.tgz
tar -xvf kafka_2.13-3.6.1.tgz
cd kafka_2.13-3.6.1
```

---

### Start Zookeeper

```bash
bin/zookeeper-server-start.sh config/zookeeper.properties
```

---

### Start Kafka

```bash
bin/kafka-server-start.sh config/server.properties
```

Kafka runs on:

```
localhost:9092
```

---

## 🔧 Configuration Changes

Edit `application.properties`:

### Enable Flyway

```
spring.flyway.enabled=true
```

### Disable External Dependencies

```
is.workflow.enabled=false
upyog.mdms.v2.enabled=false
notif.sms.enabled=false
notif.email.enabled=false
```

---

## 🔗 Required Local Services

Ensure these services are running:

| Service            | Port |
| ------------------ | ---- |
| User Service       | 6161 |
| Encryption Service | 8083 |
| ID Generation      | 8087 |
| Billing Service    | 8088 |
| URL Shortener      | 8282 |

---

## 🏗️ Build the Project

```bash
cd advertisement-service
mvn clean install
```

---

## ▶️ Run the Application

```bash
mvn spring-boot:run
```

OR

```bash
java -jar target/*.jar
```

---

## 🌐 Access the Service

```
http://localhost:8080/adv-services
```

---

## ⚠️ Common Issues & Fixes

### ❌ Java Compilation Error

```
NoSuchFieldError: JCTree
```

✔ Use Java 11

---

### ❌ Kafka Not Connecting

✔ Ensure both Zookeeper and Kafka are running

---

### ❌ PostgreSQL Connection Failed

✔ Verify:

* Username: postgres
* Password: postgres
* Port: 5432

---

### ❌ Port Already in Use

```bash
sudo lsof -i :8080
kill -9 <PID>
```

---

## 💡 Notes

* External services (MDMS, Workflow, HRMS) are disabled for local setup
* For production, enable them
* Logs will help debug issues

---

## 📌 Conclusion

Following these steps, you can successfully run the Advertisement Service locally on Linux.

---

## 👨‍💻 Author

Amit Kumar

---
