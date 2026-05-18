@echo off
mysql -u root -ppassword < "C:\FullStackAgent\Result\db.sql"
javac -cp "C:\FullStackAgent\JAR\mysql-connector-j-9.6.0.jar;C:\FullStackAgent\JAR\gson-2.10.1.jar" "C:\FullStackAgent\Result\Main.java"
javac -cp "C:\FullStackAgent\Result;C:\FullStackAgent\JAR\mysql-connector-j-9.6.0.jar;C:\FullStackAgent\JAR\gson-2.10.1.jar;C:\FullStackAgent\JAR\junit-platform-console-standalone-6.1.0-M1.jar" "C:\FullStackAgent\Result2\MainTest.java"
java -jar "C:\FullStackAgent\JAR\junit-platform-console-standalone-6.1.0-M1.jar" execute --class-path "C:\FullStackAgent\Result;C:\FullStackAgent\JAR\mysql-connector-j-9.6.0.jar;C:\FullStackAgent\JAR\gson-2.10.1.jar" --select-class MainTest
java -cp "C:\FullStackAgent\Result;C:\FullStackAgent\JAR\mysql-connector-j-9.6.0.jar;C:\FullStackAgent\JAR\gson-2.10.1.jar" Main
pause