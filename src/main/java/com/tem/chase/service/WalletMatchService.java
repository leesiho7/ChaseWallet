package com.tem.chase.service;

import com.tem.chase.dto.TransactionDto;
import com.tem.chase.entity.SmartWallet;
import com.tem.chase.repository.SmartWalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WalletMatchService {

    private final SmartWalletRepository repository;
    private final TelegramBotService telegramService;

    public void checkAndNotify(TransactionDto tx) {
        repository.findById(tx.walletAddress()).ifPresent(wallet -> {
            String message = buildAlertMessage(wallet, tx);
            telegramService.sendMessage(message);
        });
    }

    private String buildAlertMessage(SmartWallet wallet, TransactionDto tx) {
        String polymarketUrl = "https://polymarket.com/profile/" + tx.walletAddress();
        String polygonscanUrl = "https://polygonscan.com/tx/" + tx.txHash();

        return String.format(
            "🚨 <b>[Smart Money Alert!]</b>\n\n" +
            "👤 별칭: <b>%s</b>\n" +
            "📊 승률: <b>%.1f%%</b>\n" +
            "💰 거래금액: <b>%.2f %s</b>\n" +
            "🌐 플랫폼: %s\n\n" +
            "🔗 <a href='https://polygonscan.com/tx/%s'>폴리곤스캔에서 확인</a>\n" +
            "🖥️ <a href='https://crysta-untwirling-temporally.ngrok-free.dev'>실시간 대시보드 보기</a>",
            wallet.getNickname(),
            wallet.getWinRate() != null ? wallet.getWinRate() : 0.0,
            tx.amount(),
            tx.tokenSymbol(),
            tx.platform(),
            polymarketUrl,
            polygonscanUrl
        );
    }
}
