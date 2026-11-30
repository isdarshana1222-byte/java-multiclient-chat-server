# Multi-Client Java Group Chat Server

Multi-threaded TCP socket chat server and client built in Java (`COMP1549` coursework), featuring automatic coordinator election, private messaging, and JUnit 5 unit tests.

## Key Features
- Multi-threaded client handling via `Server`, `ServerManager` (Singleton), and `ClientHandler`
- Automatic coordinator assignment for the first connected client and re-election when the coordinator disconnects
- Broadcast messaging, private messaging (`/msg <username> <message>`), active member list (`/members`), and timestamped history (`/log`)
- JUnit 5 test suite (`ServerTest.java`) verifying singleton invariants and real loopback socket client registration

## How to Compile & Run
```bash
cd src
javac Client.java ClientHandler.java Server.java ServerManager.java
java Server
```
In separate terminals, launch clients:
```bash
java Client
```
