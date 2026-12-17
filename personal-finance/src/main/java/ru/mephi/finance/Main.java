package ru.mephi.finance;

import ru.mephi.finance.cli.FinanceCliController;
import ru.mephi.finance.repository.FileUserRepository;
import ru.mephi.finance.repository.FileWalletRepository;
import ru.mephi.finance.repository.UserRepository;
import ru.mephi.finance.repository.WalletRepository;
import ru.mephi.finance.service.*;
import ru.mephi.finance.web.FinanceHttpServer;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        String dataDirEnv = System.getenv("DATA_DIR");
        Path dataDir = Paths.get(dataDirEnv != null && !dataDirEnv.isBlank() ? dataDirEnv : "data");
        UserRepository userRepository = new FileUserRepository(dataDir.resolve("users.json"));
        WalletRepository walletRepository = new FileWalletRepository(dataDir.resolve("wallets"));

        AuthService authService = new AuthService(userRepository);
        NotificationService notificationService = new NotificationService();
        CsvExportImportService csvService = new CsvExportImportService();
        FinanceService financeService = new FinanceServiceImpl(walletRepository, notificationService, csvService);

        boolean serverMode = Arrays.asList(args).contains("--server")
                || "server".equalsIgnoreCase(System.getenv("APP_MODE"));

        if (serverMode) {
            int port = resolvePort(System.getenv("PORT"), 8080);
            try {
                FinanceHttpServer httpServer = new FinanceHttpServer(authService, financeService, port);
                Runtime.getRuntime().addShutdownHook(new Thread(httpServer::stop));
                httpServer.start();
                System.out.println("Personal Finance HTTP server started on port " + httpServer.getPort());
            } catch (IOException e) {
                System.err.println("Failed to start HTTP server: " + e.getMessage());
                System.exit(1);
            }
            return;
        }

        FinanceCliController controller = new FinanceCliController(authService, financeService, System.in, System.out);

        controller.run();
    }

    private static int resolvePort(String rawPort, int defaultPort) {
        if (rawPort == null || rawPort.isBlank()) {
            return defaultPort;
        }
        try {
            int parsed = Integer.parseInt(rawPort.trim());
            return parsed > 0 && parsed <= 65535 ? parsed : defaultPort;
        } catch (NumberFormatException e) {
            return defaultPort;
        }
    }
}
