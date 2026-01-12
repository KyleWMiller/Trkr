package com.portfolio.scanner.domain.entity;

public enum TransactionType {
    Payment,
    OfferCreate,
    OfferCancel,
    TrustSet,
    AccountSet,
    SetRegularKey,
    SignerListSet,
    EscrowCreate,
    EscrowFinish,
    EscrowCancel,
    PaymentChannelCreate,
    PaymentChannelFund,
    PaymentChannelClaim,
    CheckCreate,
    CheckCash,
    CheckCancel,
    DepositPreauth,
    TicketCreate,
    NFTokenMint,
    NFTokenBurn,
    NFTokenCreateOffer,
    NFTokenCancelOffer,
    NFTokenAcceptOffer,
    AMMCreate,
    AMMDeposit,
    AMMWithdraw,
    AMMVote,
    AMMBid,
    AMMDelete,
    Clawback,
    XChainCreateBridge,
    XChainModifyBridge,
    XChainCreateClaimId,
    XChainCommit,
    XChainClaim,
    XChainAccountCreateCommit,
    XChainAddClaimAttestation,
    XChainAddAccountCreateAttestation,
    Unknown;

    public static TransactionType fromString(String type) {
        try {
            return TransactionType.valueOf(type);
        } catch (IllegalArgumentException e) {
            return Unknown;
        }
    }
}
