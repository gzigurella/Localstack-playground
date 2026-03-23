package com.hr.analytics.employee.application.command;

import com.hr.analytics.employee.domain.command.Command;

/**
 * Interface for dispatching commands to their respective handlers.
 * 
 * <p>The CommandBus is a core component of the CQRS pattern, responsible for
 * routing commands to the appropriate handlers. It decouples the sender of
 * a command from its handler, enabling loose coupling and better testability.</p>
 * 
 * <p>Commands are dispatched based on their type, and each command type has
 * exactly one registered handler. The command bus is responsible for:</p>
 * <ul>
 *   <li>Routing commands to their handlers</li>
 *   <li>Handling errors that occur during command execution</li>
 *   <li>Providing thread-safe command dispatching</li>
 * </ul>
 * 
 * <p>Usage example:</p>
 * <pre>{@code
 * @Inject
 * CommandBus commandBus;
 * 
 * // Dispatch a command
 * commandBus.dispatch(createEmployeeCommand);
 * }</pre>
 * 
 * @see CommandHandler
 * @see Command
 */
public interface CommandBus {
    
    /**
     * Dispatches a command to its registered handler.
     * 
     * <p>The command bus will locate the appropriate handler based on the
     * command type and invoke it. If no handler is registered for the
     * command type, an exception is thrown.</p>
     * 
     * <p>This method blocks until the command has been processed.</p>
     * 
     * @param <C> the type of command to dispatch
     * @param command the command to dispatch
     * @throws NullPointerException if command is null
     * @throws CommandHandlerNotFoundException if no handler is registered for the command type
     * @throws CommandExecutionException if the handler throws an exception
     */
    <C extends Command> void dispatch(C command);
    
    /**
     * Registers a handler for a specific command type.
     * 
     * <p>Only one handler can be registered per command type. If a handler
     * is already registered for the command type, it will be replaced.</p>
     * 
     * @param <C> the type of command
     * @param commandType the class of the command
     * @param handler the handler to register
     * @throws NullPointerException if commandType or handler is null
     */
    <C extends Command> void registerHandler(Class<C> commandType, CommandHandler<C> handler);
    
    /**
     * Checks if a handler is registered for the given command type.
     * 
     * @param commandType the command type to check
     * @return true if a handler is registered
     */
    boolean hasHandlerFor(Class<? extends Command> commandType);
    
    /**
     * Exception thrown when no handler is found for a command type.
     */
    final class CommandHandlerNotFoundException extends RuntimeException {
        
        private static final long serialVersionUID = 1L;
        
        public CommandHandlerNotFoundException(Class<? extends Command> commandType) {
            super("No handler registered for command type: " + commandType.getName());
        }
    }
    
    /**
     * Exception thrown when command execution fails.
     */
    final class CommandExecutionException extends RuntimeException {
        
        private static final long serialVersionUID = 1L;
        
        public CommandExecutionException(String message, Throwable cause) {
            super(message, cause);
        }
        
        public CommandExecutionException(String message) {
            super(message);
        }
    }
}
