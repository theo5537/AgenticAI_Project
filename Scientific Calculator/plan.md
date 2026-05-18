[x] Create the main `JFrame` for the calculator window, set its title, size, and default close operation.
[x] Add a `JTextArea` for displaying input and results, ensure it is non-editable by direct typing but allows caret movement.
[x] Create separate `JPanel`s for organizing different button groups (e.g., numbers, basic operators, scientific functions).
[x] Add `JButton`s for numbers (0-9) and basic arithmetic operators (+, -, *, /) to the respective button panels.
[x] Arrange the display area and button panels within the `JFrame` using appropriate layout managers (e.g., `BorderLayout`, `GridLayout`, `GridBagLayout`).
[x] Implement a `java.awt.event.ActionListener` that all number and operator buttons will share, to append their respective text to the `JTextArea` display at the current caret position.
[x] Implement a `java.awt.event.KeyListener` for the `JTextArea` display to capture keyboard input for numbers, operators, and basic editing like backspace and delete, ensuring input occurs at the caret position.
[x] Add an "Equals" (`=`) button and a "Clear" (`C`) button to the UI.
[x] Update the shared `ActionListener` to handle the "C" button, clearing the `JTextArea` display and resetting any internal calculation state.
[x] Create a `static nested class` named `CalculatorLogic` within the main class to encapsulate all calculation logic.
[x] Within `CalculatorLogic`, define a `static nested enum` named `Operator` to represent arithmetic operations and their precedence.
[x] Implement a method within `CalculatorLogic` to parse an infix expression string from the `JTextArea` into a sequence of tokens (numbers, operators, functions).
[x] Implement a method within `CalculatorLogic` to convert the infix token sequence to Reverse Polish Notation (RPN) using the Shunting-Yard algorithm.
[x] Implement a method within `CalculatorLogic` to evaluate the RPN token sequence and return the calculated result.
[x] Update the shared `ActionListener` to handle the "Equals" button, retrieving the expression from the `JTextArea`, passing it to `CalculatorLogic` for evaluation, and displaying the result in the `JTextArea`.
[x] Add `JButton`s for scientific functions (e.g., `sin`, `cos`, `tan`, `log`, `ln`, `sqrt`, `^`), parentheses `(` and `)`, and a decimal point `.` to the UI.
[x] Update the shared `ActionListener` to handle scientific function buttons, appending the function name with an opening parenthesis (e.g., "sin(") and placing the caret inside the parentheses.
[x] Extend the `CalculatorLogic.Operator` enum to include scientific functions, and update the parsing and RPN evaluation methods to correctly handle these functions and parentheses.
[x] Create a `static nested class` named `HistoryManager` within the main class to handle persistence of calculation history.
[x] Implement methods within `HistoryManager` to append calculated expressions and their results to an internal `List<String>`.
[x] Implement a method within `HistoryManager` to write the entire history list to a specified text file (e.g., "calculator_history.txt").
[x] Implement a method within `HistoryManager` to read history entries from the specified text file into the internal list, called upon application startup.
[x] Integrate `HistoryManager` with the "Equals" button logic to save each successful calculation (expression and result) to the history.
[x] Add a "History" button to the calculator UI.
[x] Implement an `ActionListener` for the "History" button to create and display a `JDialog` or new `JFrame` containing a scrollable `JTextArea` or `JList` that displays the history retrieved from `HistoryManager`.
[x] Refine the `KeyListener` for the `JTextArea` display to accurately control the caret position using left and right arrow keys.
[x] Ensure that all new input (numbers, operators, functions, keyboard input) is correctly inserted at the current caret position in the `JTextArea`, rather than always at the end.