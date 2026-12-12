@echo off
chcp 65001 >nul
title order-service
cd /d "%~dp0backend\order-service"
call mvnw.cmd spring-boot:run %*
