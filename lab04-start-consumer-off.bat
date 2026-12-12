@echo off
chcp 65001 >nul
title order-service (Consumer tam ngung)
cd /d "%~dp0backend\order-service"
call mvnw.cmd spring-boot:run -Dspring-boot.run.arguments=--spring.rabbitmq.listener.simple.auto-startup=false
