import cookies from 'browser-cookies';

const LOG_LEVELS = ['DEBUG', 'INFO', 'WARN', 'ERROR'] as const;
type LogLevel = typeof LOG_LEVELS[number];

const STORAGE_KEY = 'app-logs';
const MAX_LOGS = 100;

class AppLogger {
    private static instance: AppLogger;
    private logLevel: LogLevel = 'INFO';
    private logs: Array<{level: LogLevel; message: string; timestamp: string}> = [];

    private constructor() {
        this.loadLogs();
        this.initializeFromEnv();
    }

    public static getInstance(): AppLogger {
        if (!AppLogger.instance) {
            AppLogger.instance = new AppLogger();
        }
        return AppLogger.instance;
    }

    public initializeFromEnv(): void {
        const envLogLevel = process.env.VUE_APP_LOG_LEVEL?.toUpperCase();
        if (envLogLevel && LOG_LEVELS.includes(envLogLevel as LogLevel)) {
            this.logLevel = envLogLevel as LogLevel;
        }
    }

    private getLogLevelPriority(level: LogLevel): number {
        return LOG_LEVELS.indexOf(level);
    }

    private shouldLog(level: LogLevel): boolean {
        return this.getLogLevelPriority(level) >= this.getLogLevelPriority(this.logLevel);
    }

    private formatMessage(level: LogLevel, message: string): string {
        const timestamp = new Date().toISOString();
        return `[${timestamp}] [${level}] ${message}`;
    }

    private saveLog(level: LogLevel, message: string): void {
        if (!this.shouldLog(level)) return;

        const formatted = this.formatMessage(level, message);
        this.logs.unshift({level, message: formatted, timestamp: new Date().toISOString()});
        
        // Ограничиваем количество логов
        if (this.logs.length > MAX_LOGS) {
            this.logs = this.logs.slice(0, MAX_LOGS);
        }
        
        this.saveToStorage();
    }

    private saveToStorage(): void {
        try {
            localStorage.setItem(STORAGE_KEY, JSON.stringify(this.logs));
        } catch (e) {
            console.error('Failed to save logs to localStorage:', e);
        }
    }

    private loadLogs(): void {
        try {
            const stored = localStorage.getItem(STORAGE_KEY);
            if (stored) {
                this.logs = JSON.parse(stored);
            }
        } catch (e) {
            console.error('Failed to load logs from localStorage:', e);
        }
    }

    // Перегрузки методов для совместимости
    public debug(message: string, category?: string, metadata?: any): void {
        const fullMessage = category ? `[${category}] ${message}` : message;
        if (metadata) {
            this.saveLog('DEBUG', `${fullMessage} ${JSON.stringify(metadata)}`);
        } else {
            this.saveLog('DEBUG', fullMessage);
        }
        if (this.shouldLog('DEBUG')) {
            if (metadata) {
                console.debug(`[DEBUG] ${fullMessage}`, metadata);
            } else {
                console.debug(`[DEBUG] ${fullMessage}`);
            }
        }
    }

    public info(message: string, category?: string, metadata?: any): void {
        const fullMessage = category ? `[${category}] ${message}` : message;
        if (metadata) {
            this.saveLog('INFO', `${fullMessage} ${JSON.stringify(metadata)}`);
        } else {
            this.saveLog('INFO', fullMessage);
        }
        if (this.shouldLog('INFO')) {
            if (metadata) {
                console.info(`[INFO] ${fullMessage}`, metadata);
            } else {
                console.info(`[INFO] ${fullMessage}`);
            }
        }
    }

    public warn(message: string, category?: string, metadata?: any): void {
        const fullMessage = category ? `[${category}] ${message}` : message;
        if (metadata) {
            this.saveLog('WARN', `${fullMessage} ${JSON.stringify(metadata)}`);
        } else {
            this.saveLog('WARN', fullMessage);
        }
        if (this.shouldLog('WARN')) {
            if (metadata) {
                console.warn(`[WARN] ${fullMessage}`, metadata);
            } else {
                console.warn(`[WARN] ${fullMessage}`);
            }
        }
    }

    public error(message: string, category?: string, metadata?: any): void {
        const fullMessage = category ? `[${category}] ${message}` : message;
        if (metadata) {
            this.saveLog('ERROR', `${fullMessage} ${JSON.stringify(metadata)}`);
        } else {
            this.saveLog('ERROR', fullMessage);
        }
        if (this.shouldLog('ERROR')) {
            if (metadata) {
                console.error(`[ERROR] ${fullMessage}`, metadata);
            } else {
                console.error(`[ERROR] ${fullMessage}`);
            }
        }
    }

    public getLogs(): Array<{level: LogLevel; message: string; timestamp: string}> {
        return this.logs;
    }

    public clearLogs(): void {
        this.logs = [];
        localStorage.removeItem(STORAGE_KEY);
    }

    public exportLogs(filename = 'logs.json'): void {
        const blob = new Blob([JSON.stringify(this.logs, null, 2)], {type: 'application/json'});
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = filename;
        a.click();
        URL.revokeObjectURL(url);
    }
}

const Logger = AppLogger.getInstance();

// Утилиты для логирования
export const LoggerUtils = {
    initializeFromEnv: () => Logger.initializeFromEnv(),
    getLogs: () => Logger.getLogs(),
    clearLogs: () => Logger.clearLogs(),
    exportLogs: (filename?: string) => Logger.exportLogs(filename)
};

export default Logger;
