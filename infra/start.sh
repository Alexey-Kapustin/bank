#!/bin/sh
set -eu
case "$SERVICE" in
  users) main=dev.riverbank.users.UsersApplication ;;
  accounts) main=dev.riverbank.accounts.AccountsApplication ;;
  payments) main=dev.riverbank.payments.PaymentsApplication ;;
  cards) main=dev.riverbank.cards.CardsApplication ;;
  loans) main=dev.riverbank.loans.LoansApplication ;;
  deposits) main=dev.riverbank.deposits.DepositsApplication ;;
  notifications) main=dev.riverbank.notifications.NotificationsApplication ;;
  analytics) main=dev.riverbank.analytics.AnalyticsApplication ;;
  auth) main=dev.riverbank.auth.AuthApplication ;;
  *) exit 2 ;;
esac
exec java -XX:MaxRAMPercentage=70 -cp "/app/$SERVICE/*:/app/lib/*" "$main"
