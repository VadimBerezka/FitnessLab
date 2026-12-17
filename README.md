# Лабораторная работа №7 — FitnessLab

Java 17, Maven. Внешние параметры находятся в `config/dev.properties` и `config/test.properties`; они не упаковываются в JAR. `APP_ENV` выбирает конфигурацию, а аргумент командной строки может указать явный путь к файлу.

## Запуск

Из каталога `FitnessLab` в PowerShell:

```powershell
mvn clean package
$env:APP_ENV = 'dev'
java -jar target/fitness-lab-1.0-SNAPSHOT.jar
```

Для `test`:

```powershell
$env:APP_ENV = 'test'
java -jar target/fitness-lab-1.0-SNAPSHOT.jar
```

Либо задайте путь явно: `java -jar target/fitness-lab-1.0-SNAPSHOT.jar config/test.properties`. Программа выводит окружение, лимит и длительность тренировки и печатает сценарии записи: успех, заполнение мест, повторную запись. Метрики доступны по URL, который программа печатает при запуске. Значение `metrics.port=0` просит ОС выбрать свободный порт, поэтому запуск не конфликтует с другим процессом на стандартном порту 8080. Чтобы закрепить порт, укажите свободное значение от 1 до 65535 в конфигурации. Для завершения нажмите Enter в консоли.

Проверка неверной конфигурации должна сообщить ожидаемую ошибку (лимит участников равен нулю):

```powershell
mvn exec:java "-Dexec.mainClass=com.fitness.config.ConfigCheck" "-Dexec.args=config/invalid.properties --expect-invalid"
```

JUnit и статический анализ отдельно: `mvn test` и `mvn checkstyle:check`.

## Jenkins

Создайте Pipeline Job из удаленного Git репозитория с `Jenkinsfile`. На агенте Jenkins должны быть Maven в `C:\Apps\apache-maven-3.9.16` и Java 17. В Jenkins Credentials добавьте фиктивную запись типа **Secret text** с ID `fitness-test-secret`; значение не выводится. Запустите Build with Parameters и выберите `dev` или `test`. Pipeline собирает проект, запускает Checkstyle и JUnit, упаковывает JAR, проверяет выбранный properties файл, подтверждает ожидаемый отказ для `invalid.properties`, запускает сценарий записей в выбранном окружении и архивирует JAR с отчетом тестов. Число успешных записей и сообщение об отказе в Console Output будут отличаться для `dev` и `test`.

## Что показать

1. `config/dev.properties` и `config/test.properties`, сравнить лимит мест и длительность.
2. Выполнить два запуска и показать, что вывод меняется для одного и того же кода/JAR.
3. Показать успешные и отклоненные записи клиентов, открыть `/metrics`.
4. Запустить неверную конфигурацию и показать сообщение валидации.
5. Показать тесты и Checkstyle локально.
6. В Jenkins выбрать окружение, показать стадии Pipeline, отчет тестов и архивированный JAR. В Jenkins Credentials показать только наличие ID, не открывая значение.

Перед сдачей сохраните проект в Git и отправьте в удаленный репозиторий, подключенный к Jenkins Job. Не коммитьте реальные секреты.
