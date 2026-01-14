#!/bin/sh

# Простой gradle wrapper для GitHub Actions
exec java -jar gradle/wrapper/gradle-wrapper.jar "$@"
