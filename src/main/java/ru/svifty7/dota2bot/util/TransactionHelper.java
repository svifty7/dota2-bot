package ru.svifty7.dota2bot.util;

import java.util.function.Supplier;

/**
 * Утилитарный сервис для работы с транзакциями
 */
public interface TransactionHelper {

    /**
     * Выполнить код в существующей транзакции или новой, если нет текущей
     *
     * @param supplier Код для выполнения в транзакции
     * @param <T>      Тип возвращаемого объекта
     * @return Результат, возвращаемый supplier
     */
    @SuppressWarnings("unused")
    <T> T runInTransaction(Supplier<T> supplier);

    /**
     * Выполнить код в существующей транзакции или новой, если нет текущей
     *
     * @param runnable Код для выполнения в транзакции
     */
    @SuppressWarnings("unused")
    void runInTransaction(Runnable runnable);

    /**
     * Выполнить код в новой транзакции даже если есть текущая
     *
     * @param supplier Код для выполнения в транзакции
     * @param <T>      Тип возвращаемого объекта
     * @return Результат, возвращаемый supplier
     */
    @SuppressWarnings("Unused, UnusedReturnValue")
    <T> T runInNewTransaction(Supplier<T> supplier);

    /**
     * Выполнить код в новой транзакции даже если есть текущая
     *
     * @param runnable Код для выполнения в транзакции
     */
    @SuppressWarnings("unused")
    void runInNewTransaction(Runnable runnable);
}
