# Kiosk Bookkeeping, Inventory & M-Pesa Payment System

A native Android mobile application built with Java that helps small retail kiosks digitize daily bookkeeping, track remaining stock levels, calculate real-time profits, and simulate mobile money checkouts via Safaricom's Daraja API (M-Pesa Express Sandbox).
Developed as a Final Year Computer Science Project, this application replaces error-prone paper notebooks with a structured digital ledger that links inventory movement directly to sales revenue and profit margins.

## Project Overview

Micro-retailers and kiosks handle high volumes of daily transactions, yet most rely on manual paper records that make it difficult to track true profit margins, monitor remaining stock, or reconcile digital payments. This project solves that problem by providing:
- Automated Profit & Margin Calculation: Tracks buying price vs. selling price on every recorded sale to give kiosk owners accurate, real-time net profit figures.
- Inventory-Linked Bookkeeping: Automatically deducts sold quantities from available stock so digital records always reflect how many items are left on the shelf.
- Digital Payment Integration (M-Pesa Express Simulation): Integrates Safaricom's Daraja Sandbox API to simulate seamless STK Push customer checkouts.

## Current Features

- Inventory Management: Add products with buying price, selling price, and initial quantity, automatically updating how many units are left after every sale.
- Sales & Profit Bookkeeping: Logs daily sales and calculates gross revenue and net profit per item and per day without manual math.
- M-Pesa Express (STK Push) Simulation: Connects to the Safaricom Daraja Sandbox environment to simulate triggering USSD PIN prompts on customer devices during checkout.
- OAuth 2.0 Token Handling: Securely authenticates API requests against Daraja endpoints using short-lived Bearer tokens and Base64-encoded credentials.

Tech Stack

- Language & Platform: Java (Android SDK), XML Layouts
- Networking & APIs: Safaricom Daraja API (Sandbox – OAuth 2.0 & Lipa Na M-Pesa Online / STK Push), Retrofit2 / OkHttp
- Database: SQLite / Room 
- Security: HTTPS/TLS encryption, isolated API credentials (local.properties / secrets.properties), input validation

## Security & Data Integrity Practices

- Credential Isolation: Daraja Sandbox Consumer Keys, Consumer Secrets, and Passkeys are excluded from version control to prevent accidental exposure.
- Consistent Stock-to-Ledger State: Ensures inventory deductions and profit calculations occur atomically so stock counts remain aligned with recorded sales.
- Sandbox Environment Separation: Explicitly isolates test credentials and simulated payment flows from production financial endpoints.

Getting Started (Local Setup)


Prerequisites

- Android Studio & JDK 17+
- Safaricom Developer Portal account (Sandbox Consumer Key, Secret, and Passkey)

Installation

1. Clone the repository:
```bash
git clone https://github.com/yourusername/project-name.git
```
... this just works with Android Studio

## Future Roadmap & Architectural Evolution

To scale the application for real-world adoption and long-term maintainability, the following upgrades are planned:
- Java to Kotlin Migration: Refactoring the codebase from Java to Kotlin (utilising Coroutines and modern Android Jetpack components) to improve null-safety, reduce boilerplate code, and streamline long-term maintenance.
- Modernized UI/UX: Redesigning screens with Material Design 3 for faster checkout workflows and clearer financial readability.
- Visual Financial & Sales Analytics: Adding interactive graphs and charts (e.g., MPAndroidChart) to visualize daily/monthly profit trends and top-selling items.
- Proactive Inventory Alerts: Implementing automated lists and notifications for low-stock items (reorder thresholds) and expired or near-expiry products to minimize spoilage losses.
- Production M-Pesa Live Deployment: Transitioning the Daraja integration from Sandbox simulation to live Till/Paybill production endpoints with a dedicated webhook server.
- updating the docs
