# Лабораторона робота №4. Virtual Threads & Performance Benchmarking
### Виконав ІО-45 Опаца Святослав
Номер у групі: 9

Варіант: 9 % 3 = 0

Virtual Threads виконали 10 000 запитів за 1 с проти ~25 хв у ThreadPool і CompletableFuture, тобто швидше приблизно в 1500 разів. Пули з 10 потоків обмежені кількістю потоків ОС: блокуючий sleep займає потік, запити стоять у черзі, тому p50 дорівнює 747 с проти 0.69 с. CompletableFuture без збільшення пулу від ThreadPool не відрізняється (різниця близько 0.4%), бо асинхронний API не знімає блокування потоків.

Approach             Total, s   Throughput   p50 ms   p95 ms   p99 ms Peak threads   Heap, MB
ThreadPool             1498.9       6.7/s 747302.5 1424147.6 1483947.6           30         58
CompletableFuture      1504.3       6.6/s 760153.3 1453450.4 1495593.3           30         55
VirtualThreads            1.0    9935.2/s    685.2    799.4    832.1           21        124

`./gradlew run` - запустити бенчмарк
