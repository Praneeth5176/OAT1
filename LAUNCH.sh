#!/bin/bash
# 🚀 Stage 1 React Frontend - Launch Script
#
# This script demonstrates how to run the frontend

echo "╔════════════════════════════════════════════════════════════╗"
echo "║     PKI & KMS Portal - Stage 1 React Frontend             ║"
echo "║                                                            ║"
echo "║  Automotive OTA Security Management System                ║"
echo "╚════════════════════════════════════════════════════════════╝"
echo ""

# Change to project directory
cd /home/ganji.praneeth/Downloads/demo

echo "📦 Step 1: Install Dependencies"
echo "Command: npm install"
echo ""
echo "This will install:"
echo "  ✓ React (19.2.4)"
echo "  ✓ React Router (7.13.2)"
echo "  ✓ Axios (1.14.0)"
echo "  ✓ Vite (8.0.3)"
echo ""
echo "Run this once after cloning the repo."
echo ""

echo "🚀 Step 2: Start Development Server"
echo "Command: npm run dev"
echo ""
echo "This will:"
echo "  ✓ Start Vite dev server on port 3000"
echo "  ✓ Enable hot module replacement (HMR)"
echo "  ✓ Proxy API calls to backend (port 8080)"
echo "  ✓ Open your browser to http://localhost:3000"
echo ""

echo "🔐 Step 3: Login to Portal"
echo ""
echo "Use these credentials:"
echo "  Email:        admin@example.com"
echo "  Password:     password123"
echo "  Organization: OEM-A (HISOL)"
echo "  MFA Code:     123456"
echo ""

echo "📊 You'll see:"
echo "  ✓ Dashboard with statistics"
echo "  ✓ System health status"
echo "  ✓ Quick action buttons"
echo "  ✓ Recent activity feed"
echo "  ✓ 7-stage navigation menu"
echo ""

echo "🏗️  Step 4: Build for Production"
echo "Command: npm run build"
echo ""
echo "This will:"
echo "  ✓ Minify and optimize bundle"
echo "  ✓ Output to src/main/resources/static/dist/"
echo "  ✓ Create production-ready files"
echo ""

echo "════════════════════════════════════════════════════════════"
echo ""

# Check if npm is installed
if ! command -v npm &> /dev/null; then
    echo "❌ npm is not installed!"
    echo ""
    echo "Install Node.js from: https://nodejs.org/"
    exit 1
fi

echo "✅ Prerequisites Check:"
echo "  Node.js: $(node --version)"
echo "  npm:     $(npm --version)"
echo ""

# Check if in correct directory
if [ ! -f "package.json" ]; then
    echo "❌ Error: package.json not found!"
    echo ""
    echo "Make sure you're in the project directory:"
    echo "  cd /home/ganji.praneeth/Downloads/demo"
    exit 1
fi

echo "📁 Project Directory: $(pwd)"
echo ""

# Offer to run npm install
read -p "Would you like to run 'npm install' now? (y/n) " -n 1 -r
echo
if [[ $REPLY =~ ^[Yy]$ ]]; then
    echo ""
    echo "Installing dependencies..."
    npm install
    echo ""
    echo "✅ Dependencies installed!"
    echo ""
fi

# Offer to run dev server
read -p "Would you like to start the dev server? (y/n) " -n 1 -r
echo
if [[ $REPLY =~ ^[Yy]$ ]]; then
    echo ""
    echo "Starting development server..."
    echo ""
    echo "⏳ Vite is compiling... (this takes ~5-10 seconds)"
    echo ""
    echo "Once running, open your browser to:"
    echo "  👉 http://localhost:3000"
    echo ""
    echo "Press Ctrl+C to stop the server"
    echo ""
    npm run dev
fi

echo ""
echo "════════════════════════════════════════════════════════════"
echo "For more information, read:"
echo "  📖 QUICK_START.md"
echo "  📖 FRONTEND_STAGE1.md"
echo "  📖 STAGE1_ARCHITECTURE.md"
echo "════════════════════════════════════════════════════════════"

