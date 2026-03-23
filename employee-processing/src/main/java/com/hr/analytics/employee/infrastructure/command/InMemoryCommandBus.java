package com.hr.analytics.employee.infrastructure.command;

import com.hr.analytics.employee.application.command.CommandBus;
import com.hr.analytics.employee.application.command.CommandHandler;
import com.hr.analytics.employee.domain.command.Command;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * In-memory implementation of the CommandBus using CDI.
 * 
 * <p>This implementation uses a {@link ConcurrentHashMap} for thread-safe
 * handler registration and dispatching. Handlers are auto-discovered via
 * CDI injection and registered at startup.</p>
 * 
 * <p>Features:</p>
 * <ul>
 *   <li>Thread-safe handler registration using ConcurrentHashMap</li>
 *   <li>Automatic handler discovery via CDI</li>
 *   <li>Support for runtime handler registration</li>
 *   <li>Comprehensive logging</li>
 * </ul>
 * 
 * <p>Usage:</p>
 * <pre>{@code
 * @Inject
 * CommandBus commandBus;
 * 
 * // Dispatch a command
 * commandBus.dispatch(new CreateEmployee(...));
 * }</pre>
 * 
 * @see CommandBus
 * @see CommandHandler
 */
@ApplicationScoped
public class InMemoryCommandBus implements CommandBus {

    private static final Logger LOGGER = Logger.getLogger(InMemoryCommandBus.class.getName());

    private final Map<Class<?>, CommandHandler<?>> handlers = new ConcurrentHashMap<>();
    
    private final Instance<CommandHandler<?>> handlerInstances;

    /**
     * Creates a new InMemoryCommandBus.
     * 
     * @param handlerInstances CDI instance for auto-discovering handlers
     */
    @Inject
    public InMemoryCommandBus(Instance<CommandHandler<?>> handlerInstances) {
        this.handlerInstances = handlerInstances;
    }

    /**
     * Auto-registers command handlers discovered via CDI.
     */
    @PostConstruct
    public void initialize() {
        LOGGER.log(Level.INFO, "Initializing InMemoryCommandBus with {0} handlers", handlerInstances.stream().count());
        
        for (CommandHandler<?> handler : handlerInstances) {
            registerHandlerFromInstance(handler);
        }
        
        LOGGER.log(Level.INFO, "InMemoryCommandBus initialized with {0} handlers", handlers.size());
    }

    /**
     * Extracts command type from handler and registers it.
     * 
     * @param handler the handler to register
     */
    @SuppressWarnings("unchecked")
    private void registerHandlerFromInstance(CommandHandler<?> handler) {
        try {
            // Get the generic interface type
            Type[] genericInterfaces = handler.getClass().getGenericInterfaces();
            
            for (Type genericInterface : genericInterfaces) {
                if (genericInterface instanceof ParameterizedType paramType) {
                    if (paramType.getRawType() == CommandHandler.class) {
                        Type[] typeArgs = paramType.getActualTypeArguments();
                        if (typeArgs.length > 0 && typeArgs[0] instanceof Class<?> commandType) {
                            if (Command.class.isAssignableFrom(commandType)) {
                                handlers.put((Class<? extends Command>) commandType, handler);
                                LOGGER.log(Level.FINE, "Auto-registered handler for command: {0}", 
                                    commandType.getSimpleName());
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed to auto-register handler: " + handler.getClass().getName(), e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @SuppressWarnings("unchecked")
    public <C extends Command> void dispatch(C command) {
        Objects.requireNonNull(command, "Command cannot be null");
        
        Class<?> commandType = command.getClass();
        LOGGER.log(Level.FINE, "Dispatching command: {0}", commandType.getSimpleName());
        
        CommandHandler<C> handler = (CommandHandler<C>) handlers.get(commandType);
        
        if (handler == null) {
            LOGGER.log(Level.WARNING, "No handler found for command type: {0}", commandType.getName());
            throw new CommandHandlerNotFoundException((Class<? extends Command>) commandType);
        }
        
        try {
            handler.handle(command);
            LOGGER.log(Level.FINE, "Successfully handled command: {0}", commandType.getSimpleName());
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error handling command: " + commandType.getSimpleName(), e);
            if (e instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new CommandExecutionException("Command execution failed: " + commandType.getSimpleName(), e);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @SuppressWarnings("unchecked")
    public <C extends Command> void registerHandler(Class<C> commandType, CommandHandler<C> handler) {
        Objects.requireNonNull(commandType, "Command type cannot be null");
        Objects.requireNonNull(handler, "Handler cannot be null");
        
        handlers.put(commandType, handler);
        LOGGER.log(Level.INFO, "Registered handler for command: {0}", commandType.getSimpleName());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean hasHandlerFor(Class<? extends Command> commandType) {
        return handlers.containsKey(commandType);
    }

    /**
     * Returns the number of registered handlers.
     * 
     * @return the handler count
     */
    public int getHandlerCount() {
        return handlers.size();
    }

    /**
     * Clears all registered handlers.
     * 
     * <p>This is primarily useful for testing.</p>
     */
    public void clearHandlers() {
        handlers.clear();
        LOGGER.log(Level.INFO, "Cleared all command handlers");
    }
}
