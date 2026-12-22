package com.example.core.sms

data class BankRulePreset(
    val id: String,
    val title: String,
    val category: String,
    val sampleSms: String,
    val rule: CustomBankRule
)

/**
 * Curated offline starter templates for common Pakistani bank, microfinance, and digital wallet alerts.
 * All regex patterns are strictly validated to pass [BankMessageParser.validateCustomRegex].
 */
object BankRulePresets {

    val all: List<BankRulePreset> = listOf(
        BankRulePreset(
            id = "preset_easypaisa_sent",
            title = "Easypaisa Transfer",
            category = "Wallet",
            sampleSms = "Easypaisa: Trx ID 2490123456. You have sent Rs. 2,450.00 to USMAN TARIQ on 18-12-2026 14:20. Balance: Rs. 12,550.00",
            rule = CustomBankRule(
                id = "preset_easypaisa_sent",
                label = "Easypaisa Sent",
                senderOrKeyword = "Easypaisa",
                directionOverride = "DEBIT",
                amountRegex = """sent\s+Rs\.?\s*([0-9,]+(?:\.[0-9]{1,2})?)""",
                merchantRegex = """to\s+([A-Za-z0-9 ]{2,35}?)(?=\s+on|\.)"""
            )
        ),
        BankRulePreset(
            id = "preset_jazzcash_in",
            title = "JazzCash Received",
            category = "Wallet",
            sampleSms = "You have received Rs. 8,500 from BILAL AHMED on JazzCash. Trx ID 98123456, 19-12-2026 11:05. New Balance: Rs. 24,100",
            rule = CustomBankRule(
                id = "preset_jazzcash_in",
                label = "JazzCash Credit",
                senderOrKeyword = "JazzCash",
                directionOverride = "CREDIT",
                amountRegex = """received\s+Rs\.?\s*([0-9,]+(?:\.[0-9]{1,2})?)""",
                merchantRegex = """from\s+([A-Za-z0-9 ]{2,35}?)(?=\s+on|\.)"""
            )
        ),
        BankRulePreset(
            id = "preset_sadapay_pos",
            title = "SadaPay Card Spend",
            category = "Digital Bank",
            sampleSms = "SadaPay: You spent PKR 1,850.00 at AL FATAH LAHORE on 17-12-2026 19:40. Ref 4401",
            rule = CustomBankRule(
                id = "preset_sadapay_pos",
                label = "SadaPay Spend",
                senderOrKeyword = "SadaPay",
                directionOverride = "DEBIT",
                amountRegex = """spent\s+PKR\s*([0-9,]+(?:\.[0-9]{1,2})?)""",
                merchantRegex = """at\s+([A-Za-z0-9 &\-]{2,35}?)(?=\s+on|\.)"""
            )
        ),
        BankRulePreset(
            id = "preset_nayapay_raast",
            title = "NayaPay Raast Credit",
            category = "Digital Bank",
            sampleSms = "NayaPay: Rs. 15,000.00 credited to your wallet from AYESHA KHAN via Raast on 16-12-2026 16:15",
            rule = CustomBankRule(
                id = "preset_nayapay_raast",
                label = "NayaPay Raast",
                senderOrKeyword = "NayaPay",
                directionOverride = "CREDIT",
                amountRegex = """Rs\.?\s*([0-9,]+(?:\.[0-9]{1,2})?)\s+credited""",
                merchantRegex = """from\s+([A-Za-z0-9 ]{2,35}?)(?=\s+via|\s+on|$)"""
            )
        ),
        BankRulePreset(
            id = "preset_meezan_debit",
            title = "Meezan Bank Alert",
            category = "Bank",
            sampleSms = "Meezan Bank: Your A/C ending 4567 has been debited by PKR 4,200.00 on 15-Dec-2026 13:10 at IMTIAZ STORE. Avail Bal PKR 68,500",
            rule = CustomBankRule(
                id = "preset_meezan_debit",
                label = "Meezan Debit",
                senderOrKeyword = "Meezan Bank",
                directionOverride = "DEBIT",
                amountRegex = """debited\s+by\s+PKR\s*([0-9,]+(?:\.[0-9]{1,2})?)""",
                merchantRegex = """at\s+([A-Za-z0-9 &\-]{2,35}?)(?=\.|\s+Avail|$)"""
            )
        ),
        BankRulePreset(
            id = "preset_raast_ibft",
            title = "UBL / HBL Bill Payment",
            category = "Bank",
            sampleSms = "HBL: Bill payment of Rs. 6,350 for LESCO processed on 12-Dec-2026. Card *9981",
            rule = CustomBankRule(
                id = "preset_raast_ibft",
                label = "Utility Bill Alert",
                senderOrKeyword = "Bill payment",
                directionOverride = "DEBIT",
                amountRegex = """of\s+Rs\.?\s*([0-9,]+(?:\.[0-9]{1,2})?)""",
                merchantRegex = """for\s+([A-Za-z0-9 \-]{2,28}?)(?=\s+processed|\s+on|\.|$)"""
            )
        )
    )
}
