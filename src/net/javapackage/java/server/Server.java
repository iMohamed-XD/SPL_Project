package net.javapackage.java.server;

import java.nio.file.Path;
import java.io.IOException;

public class Server{
    BankDatabase database;
    BankService service;
    public Server() throws IOException {
        database = new BankDatabase(
            Path.of("data", "accounts.txt"),
            Path.of("data", "transactions.txt")
        );
        service = new BankService(database);
    }
}