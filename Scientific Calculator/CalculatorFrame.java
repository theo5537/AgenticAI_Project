import javax.swing.JFrame;
    import javax.swing.JTextArea;
    import javax.swing.JPanel; // Import for JPanel
    import javax.swing.JButton; // Import for JButton
    import javax.swing.JDialog; // Import for JDialog
    import javax.swing.JList; // Import for JList
    import javax.swing.JScrollPane; // Import for JScrollPane
    import javax.swing.DefaultListModel; // Import for DefaultListModel
    import javax.swing.JOptionPane; // For simple error messages
    import java.awt.BorderLayout;
    import java.awt.GridLayout; // Import for GridLayout
    import java.awt.event.ActionListener; // Import for ActionListener
    import java.awt.event.ActionEvent;   // Import for ActionEvent
    import java.awt.event.KeyListener;   // Import for KeyListener
    import java.awt.event.KeyEvent;    // Import for KeyEvent
    import java.text.DecimalFormat; // Import for formatting numbers

    // Additional imports for the tokenization task
    import java.util.ArrayList;
    import java.util.List;
    import java.util.Map;
    import java.util.HashMap;
    import java.util.Arrays;
    import java.util.Set;
    import java.util.HashSet;
    import java.util.Collections;
    import java.util.Comparator; // For sorting
    import java.util.Stack; // Import for Stack, used in Shunting-Yard algorithm

    // Imports for HistoryManager persistence
    import java.io.BufferedReader;
    import java.io.BufferedWriter;
    import java.io.FileReader;
    import java.io.FileWriter;
    import java.io.IOException;
    import java.io.File; // For file operations like deletion
    import java.util.stream.Collectors; // For reading lines efficiently

    public class CalculatorFrame extends JFrame {

        // Declare the JTextArea as public static as required for automated testing
        public static JTextArea displayArea;

        // CRITICAL CODING RULE: All GUI components (Buttons, Labels, Lists) that contain game state
        // MUST be declared as public static variables. This includes all JButtons.

        // Public static JButtons for numbers
        public static JButton button0;
        public static JButton button1;
        public static JButton button2;
        public static JButton button3;
        public static JButton button4;
        public static JButton button5;
        public static JButton button6;
        public static JButton button7;
        public static JButton button8;
        public static JButton button9;
        public static JButton buttonDecimal; // For '.'

        // Public static JButtons for basic operators
        public static JButton buttonAdd; // For '+'
        public static JButton buttonSubtract; // For '-'
        public static JButton buttonMultiply; // For '*'
        public static JButton buttonDivide; // For '/'
        public static JButton buttonEquals; // For '='
        public static JButton buttonClear; // For 'C' (Clear)

        // Public static JButtons for scientific functions (examples)
        public static JButton buttonSin;
        public static JButton buttonCos;
        public static JButton buttonTan; // Corrected: Changed JButtonTan to buttonTan
        public static JButton buttonLog; // Base 10 log
        public static JButton buttonLn;  // Natural log
        public static JButton buttonSqrt; // Square Root
        public static JButton buttonPower; // For '^' or 'x^y'

        // Public static JButtons for parentheses (NEWLY ADDED)
        public static JButton buttonLeftParenthesis;
        public static JButton buttonRightParenthesis;

        // Public static JButton for History (TASK ADDITION)
        public static JButton buttonHistory;

        // Public static JList for history display (CRITICAL CODING RULE: GUI components that contain game state MUST be public static)
        public static JList<String> historyList;
        public static DefaultListModel<String> historyListModel; // Model for the historyList

        /**
         * Static nested class named CalculatorLogic to encapsulate all calculation logic.
         */
        public static class CalculatorLogic {
            // Task: Define a static nested enum named Operator to represent arithmetic operations and their precedence.
            public static enum Operator {
                ADD("+", 1, true),      // Left-associative
                SUBTRACT("-", 1, true), // Left-associative
                MULTIPLY("*", 2, true), // Left-associative
                DIVIDE("/", 2, true),   // Left-associative
                POWER("x^y", 3, false), // Right-associative
                NONE("", 0, true);      // Represents no operator or default

                private final String symbol;
                private final int precedence;
                private final boolean leftAssociative; // Added for associativity

                Operator(String symbol, int precedence, boolean leftAssociative) {
                    this.symbol = symbol;
                    this.precedence = precedence;
                    this.leftAssociative = leftAssociative;
                }

                public String getSymbol() {
                    return symbol;
                }

                public int getPrecedence() {
                    return precedence;
                }

                public boolean isLeftAssociative() {
                    return leftAssociative;
                }

                // Helper method to get Operator enum from a string symbol
                public static Operator fromSymbol(String symbol) {
                    for (Operator op : Operator.values()) {
                        if (op.getSymbol().equals(symbol)) {
                            return op;
                        }
                    }
                    return NONE; // Return NONE for unknown symbols
                }
            }
            // End of Task addition

            // The following state variables (currentNumber, currentOperator, operand1, newNumberExpected, decimalUsed, displayValue)
            // were part of an incremental calculation model. For the new task, the JTextArea itself will hold the full
            // expression. These variables are retained but will be largely unused or superseded by the direct manipulation
            // of CalculatorFrame.displayArea.
            private static String currentNumber = ""; // Stores the number currently being typed
            private static String currentOperator = ""; // Stores the last operator pressed
            private static double operand1 = 0; // First operand for binary operations
            private static boolean newNumberExpected = true; // True if next digit should start a new number
            private static boolean decimalUsed = false; // To prevent multiple decimals in a number
            private static String displayValue = ""; // What is currently shown on the display

            // New flag to manage display behavior after a result or error
            private static boolean resultDisplayed = false;

            // Helper for formatting doubles to remove trailing .0 if integer
            private static String formatDouble(double value) {
                // Use DecimalFormat to avoid scientific notation for large/small integers and limit decimals
                DecimalFormat df = new DecimalFormat("0.########"); // Max 8 decimal places, no trailing zeros
                if (value == (long) value) { // If it's an integer, display as integer
                    return String.format("%d", (long) value);
                } else {
                    return df.format(value);
                }
            }

            // This method is now effectively absorbed by direct JTextArea manipulation.
            // Keeping a placeholder, but its original role of updating displayValue then JTextArea is changed.
            private static void updateDisplayArea() {
                // CalculatorFrame.displayArea.setText(displayValue); // Original behavior
            }


            // --- NEW/MODIFIED METHODS FOR EXPRESSION BUILDING IN JTEXTAREA ---

            // Universal append method, handling the resultDisplayed state
            public static void appendToDisplay(String textToAppend) {
                String currentText = CalculatorFrame.displayArea.getText();
                int caretPosition = CalculatorFrame.displayArea.getCaretPosition();

                if (resultDisplayed) {
                    // If a result was displayed:
                    // - If the new input is a number or decimal, clear and start new.
                    // - If the new input is an operator or function prefix (like sin(), ( ), etc.), append to the result.
                    if (isNumber(textToAppend.trim()) || textToAppend.equals(".")) { // Numbers or decimal
                        CalculatorFrame.displayArea.setText(textToAppend);
                        CalculatorFrame.displayArea.setCaretPosition(textToAppend.length());
                    } else if (textToAppend.equals("(") || textToAppend.equals(")") || isFunctionPrefix(textToAppend)) { // Functions or parentheses
                        CalculatorFrame.displayArea.setText(currentText + textToAppend); // Append to current result
                        CalculatorFrame.displayArea.setCaretPosition(currentText.length() + textToAppend.length());
                    }
                    else { // Operators (+, -, *, /, x^y)
                        CalculatorFrame.displayArea.setText(currentText + textToAppend); // Append to current result
                        CalculatorFrame.displayArea.setCaretPosition(currentText.length() + textToAppend.length());
                    }
                    resultDisplayed = false;
                } else {
                    // Insert text at current caret position
                    try {
                        CalculatorFrame.displayArea.insert(textToAppend, caretPosition);
                        // Update caret position to be after the inserted text
                        CalculatorFrame.displayArea.setCaretPosition(caretPosition + textToAppend.length());
                    } catch (IllegalArgumentException e) {
                        // This can happen if caret position is invalid (e.g., negative).
                        // Fallback to append at end if insertion fails.
                        CalculatorFrame.displayArea.setText(currentText + textToAppend);
                        CalculatorFrame.displayArea.setCaretPosition(currentText.length() + textToAppend.length());
                    }
                }
            }

            // Helper to check if a string is a function prefix (like "sin(" for appending to display)
            private static boolean isFunctionPrefix(String text) {
                Set<String> prefixes = new HashSet<>(Arrays.asList("sin(", "cos(", "tan(", "log(", "ln(", "sqrt("));
                return prefixes.contains(text);
            }

            // Handles appending a digit to the expression
            public static void appendDigit(String digit) {
                appendToDisplay(digit);
                // The old internal state variables are not used by the new RPN evaluation.
                // currentNumber, newNumberExpected, etc. are effectively ignored for this task's approach.
            }

            // Handles appending a decimal point
            public static void appendDecimal() {
                String currentText = CalculatorFrame.displayArea.getText();
                int caretPosition = CalculatorFrame.displayArea.getCaretPosition();

                // Get the string before the caret
                String textBeforeCaret = currentText.substring(0, caretPosition);

                // A simple heuristic to prevent multiple decimals in the same "number" being typed.
                // This is not a full parsing, but prevents common errors.
                // It looks backward from the caret for the last operator or parenthesis
                // to determine if we are in the middle of a number.
                int lastOperatorOrParenIndex = -1;
                for (int i = textBeforeCaret.length() - 1; i >= 0; i--) {
                    char c = textBeforeCaret.charAt(i);
                    if (isOperator(String.valueOf(c)) || c == '(' || c == ')' || Character.isWhitespace(c)) {
                        lastOperatorOrParenIndex = i;
                        break;
                    }
                }

                String currentNumberSegment = textBeforeCaret.substring(lastOperatorOrParenIndex + 1);

                if (currentNumberSegment.contains(".")) {
                    // Already has a decimal in the current number segment, do nothing.
                    return;
                }

                if (currentText.isEmpty() || textBeforeCaret.matches(".*[\\+\\-\\*/x\\^y\\(]\\s*")) {
                    // If starting an expression, or after an operator/left parenthesis, prefix with "0."
                    appendToDisplay("0.");
                } else {
                    // Otherwise, just append the decimal
                    appendToDisplay(".");
                }
            }

            // Handles pressing an operator button (+, -, *, /, x^y)
            public static void processOperator(String operator) {
                String currentText = CalculatorFrame.displayArea.getText().trim();
                int caretPosition = CalculatorFrame.displayArea.getCaretPosition();

                // Prevent starting an expression with non-unary operators
                if (currentText.isEmpty() && (operator.equals("*") || operator.equals("/") || operator.equals("x^y"))) {
                    return;
                }

                // Get the character right before the caret
                String charBeforeCaret = "";
                if (caretPosition > 0) {
                    charBeforeCaret = String.valueOf(currentText.charAt(caretPosition - 1));
                }

                // Attempt to replace the last operator if one exists right before the caret.
                // This is a heuristic and simplifies display; full token parsing would be more robust.
                if (!charBeforeCaret.isEmpty()) {
                    // For single char operators
                    if (isOperator(charBeforeCaret) && !charBeforeCaret.equals("-")) { // Exclude '-' to allow unary minus
                        // Replace the operator
                        CalculatorFrame.displayArea.replaceRange(operator, caretPosition - 1, caretPosition);
                        CalculatorFrame.displayArea.setCaretPosition(caretPosition);
                        resultDisplayed = false;
                        return;
                    }
                    // Handle multi-character "x^y" replacement
                    if (caretPosition >= 3 && currentText.substring(caretPosition - 3, caretPosition).equals("x^y")) {
                        CalculatorFrame.displayArea.replaceRange(operator, caretPosition - 3, caretPosition);
                        CalculatorFrame.displayArea.setCaretPosition(caretPosition - 3 + operator.length()); // Adjust caret
                        resultDisplayed = false;
                        return;
                    }
                }
                // If no operator replaced, just insert the new operator at caret position.
                appendToDisplay(operator);
            }

            // Handles scientific functions (unary operations like sin, cos, sqrt)
            public static void processScientificFunction(String function) {
                String textToAppend = function + "(";
                // Use the existing appendToDisplay logic to handle resultDisplayed state and actual text appending
                CalculatorLogic.appendToDisplay(textToAppend);

                // Now, place the caret inside the opening parenthesis
                JTextArea display = CalculatorFrame.displayArea;
                int currentCaretPosition = display.getCaretPosition();
                // The caret should be placed right after the '(', which is (length of added text - 1) characters before currentCaretPosition
                display.setCaretPosition(currentCaretPosition - 1);
            }

            // Special handling for Power (x^y)
            public static void processPower() {
                // Delegate to processOperator, as 'x^y' is a binary operator for evaluation.
                processOperator("x^y");
            }

            // Resets all calculator state (clears the display)
            public static void clear() {
                CalculatorFrame.displayArea.setText("");
                resultDisplayed = false; // Reset the flag
                // Clear old incremental state for consistency, though it's unused by new eval.
                currentNumber = "";
                currentOperator = "";
                operand1 = 0;
                newNumberExpected = true;
                decimalUsed = false;
                displayValue = "";
            }

            // Handles the backspace action (deletes last character of displayArea)
            public static void backspace() {
                String currentText = CalculatorFrame.displayArea.getText();
                int caretPosition = CalculatorFrame.displayArea.getCaretPosition();
                if (caretPosition > 0 && !currentText.isEmpty()) {
                    CalculatorFrame.displayArea.replaceRange(null, caretPosition - 1, caretPosition);
                    CalculatorFrame.displayArea.setCaretPosition(caretPosition - 1); // Move caret back
                }
                resultDisplayed = false; // Reset the flag
            }

            /**
             * Handles the delete key action (deletes character at caret position of displayArea)
             */
            public static void deleteAtCaret() {
                String currentText = CalculatorFrame.displayArea.getText();
                int caretPosition = CalculatorFrame.displayArea.getCaretPosition();
                if (caretPosition < currentText.length() && !currentText.isEmpty()) {
                    CalculatorFrame.displayArea.replaceRange(null, caretPosition, caretPosition + 1);
                    CalculatorFrame.displayArea.setCaretPosition(caretPosition); // Caret stays in place
                }
                resultDisplayed = false; // Reset the flag
            }

            // The original `calculate()` and `processEquals()` methods are now superseded
            // by the new RPN-based evaluation `evaluateExpressionFromDisplay()`.
            // They are kept for completeness but are no longer called by the "=" button.

            // Original internal method to perform the actual binary calculation (now unused for '=' button)
            private static void calculate() {
                if (currentOperator.isEmpty() || currentNumber.isEmpty()) {
                    return; // Nothing to calculate or only one operand
                }

                double operand2;
                try {
                    operand2 = Double.parseDouble(currentNumber);
                } catch (NumberFormatException e) {
                    displayValue = "Error: Invalid Number";
                    currentNumber = "";
                    operand1 = 0;
                    currentOperator = "";
                    newNumberExpected = true;
                    decimalUsed = false;
                    return;
                }

                double calculationResult = operand1;

                try {
                    switch (currentOperator) {
                        case "+": calculationResult += operand2; break;
                        case "-": calculationResult -= operand2; break;
                        case "*": calculationResult *= operand2; break;
                        case "/":
                            if (operand2 == 0) throw new ArithmeticException("Division by zero");
                            calculationResult /= operand2;
                            break;
                        case "x^y": calculationResult = Math.pow(operand1, operand2); break;
                        default: return; // Unknown operator
                    }
                    operand1 = calculationResult; // Store result for chaining operations
                    currentNumber = String.valueOf(calculationResult); // Update currentNumber to display result
                } catch (ArithmeticException e) {
                    displayValue = "Error: " + e.getMessage();
                    currentNumber = "";
                    operand1 = 0;
                    currentOperator = "";
                    newNumberExpected = true;
                    decimalUsed = false;
                }
            }


            // Original processEquals, now superseded by evaluateExpressionFromDisplay()
            public static void processEquals() {
                if (!currentOperator.isEmpty() && !currentNumber.isEmpty()) {
                    calculate(); // Perform previous operation if applicable
                    currentOperator = ""; // Reset operator after equals
                    newNumberExpected = true;
                    decimalUsed = (operand1 % 1 != 0); // Check if result has decimal
                    displayValue = formatDouble(operand1);
                } else if (currentOperator.isEmpty() && !currentNumber.isEmpty()) {
                    // Case like "5 =", just display 5
                    displayValue = formatDouble(Double.parseDouble(currentNumber));
                    operand1 = Double.parseDouble(currentNumber);
                    currentNumber = "";
                    newNumberExpected = true;
                } else if (currentOperator.isEmpty() && currentNumber.isEmpty()) {
                    // If no current operator and no current number, repeat last operation on result
                    displayValue = formatDouble(operand1);
                }
                updateDisplayArea(); // This would update the displayArea, but we now use `evaluateExpressionFromDisplay`
            }


            /**
             * Task: Update the shared `ActionListener` to handle the "Equals" button, retrieving the expression from the `JTextArea`,
             * passing it to `CalculatorLogic` for evaluation, and displaying the result in the `JTextArea`.
             *
             * This method performs the full expression evaluation as required by the task.
             */
            public static void evaluateExpressionFromDisplay() {
                String expression = CalculatorFrame.displayArea.getText();
                if (expression.trim().isEmpty()) {
                    return; // Nothing to evaluate
                }

                try {
                    // 1. Parse infix expression into tokens
                    List<String> tokens = parseInfixExpression(expression);
                    // 2. Convert infix tokens to RPN
                    List<String> rpnTokens = infixToRpn(tokens);
                    // 3. Evaluate RPN tokens
                    double result = evaluateRpn(rpnTokens);
                    // 4. Display the formatted result in the JTextArea
                    String formattedResult = formatDouble(result);
                    CalculatorFrame.displayArea.setText(formattedResult);
                    CalculatorFrame.displayArea.setCaretPosition(formattedResult.length()); // Move caret to end
                    resultDisplayed = true; // Mark that a calculation result is now displayed

                    // NEW: Add entry to HistoryManager
                    HistoryManager.addEntry(expression, formattedResult);

                } catch (IllegalArgumentException | ArithmeticException e) {
                    // Handle parsing/evaluation errors
                    CalculatorFrame.displayArea.setText("Error: " + e.getMessage());
                    CalculatorFrame.displayArea.setCaretPosition(CalculatorFrame.displayArea.getText().length()); // Move caret to end
                    resultDisplayed = true; // Errors also count as a 'result' for input management
                } catch (Exception e) {
                    // Catch any unexpected errors
                    CalculatorFrame.displayArea.setText("Unexpected Error");
                    CalculatorFrame.displayArea.setCaretPosition(CalculatorFrame.displayArea.getText().length()); // Move caret to end
                    resultDisplayed = true;
                }
            }


            /**
             * Task: Implement a method within `CalculatorLogic` to parse an infix expression string from the `JTextArea`
             * into a sequence of tokens (numbers, operators, functions, parentheses).
             *
             * @param expression The infix expression string to parse.
             * @return A List of String tokens representing the parsed expression.
             */
            public static List<String> parseInfixExpression(String expression) {
                List<String> tokens = new ArrayList<>();
                if (expression == null || expression.trim().isEmpty()) {
                    return tokens;
                }

                // Define function keywords (longest first to avoid partial matches)
                Map<String, Integer> functionKeywordMap = new HashMap<>();
                functionKeywordMap.put("sqrt", 4);
                functionKeywordMap.put("sin", 3);
                functionKeywordMap.put("cos", 3);
                functionKeywordMap.put("tan", 3);
                functionKeywordMap.put("log", 3);
                functionKeywordMap.put("ln", 2);

                // Create a sorted list of function names (longest first)
                List<String> sortedFunctionKeywords = new ArrayList<>(functionKeywordMap.keySet());
                Collections.sort(sortedFunctionKeywords, (s1, s2) -> Integer.compare(s2.length(), s1.length()));


                // Define multi-character operators
                Set<String> multiCharOperators = new HashSet<>(Arrays.asList("x^y"));

                // Define single-character operators and parentheses
                Set<Character> singleCharTokens = new HashSet<>(Arrays.asList('+', '-', '*', '/', '(', ')', '.'));

                int i = 0;
                while (i < expression.length()) {
                    char c = expression.charAt(i);

                    // 1. Whitespace
                    if (Character.isWhitespace(c)) {
                        i++;
                        continue;
                    }

                    // 2. Numbers (digits and decimal point as part of a number)
                    // A number can start with a digit (e.g., "123", "12.5")
                    // Or it can start with a decimal point if followed by a digit (e.g., ".5" -> "0.5")
                    if (Character.isDigit(c) || (c == '.' && i + 1 < expression.length() && Character.isDigit(expression.charAt(i + 1)))) {
                        StringBuilder numBuilder = new StringBuilder();
                        boolean decimalFound = false;

                        // Handle numbers starting with a decimal point (e.g., ".5")
                        if (c == '.') {
                            numBuilder.append("0."); // Canonical form "0.5"
                            decimalFound = true;
                            i++; // Move past the initial '.'
                        }

                        // Now append digits and handle potential internal decimal point
                        while (i < expression.length()) {
                            char current = expression.charAt(i);
                            if (Character.isDigit(current)) {
                                numBuilder.append(current);
                            } else if (current == '.') {
                                if (decimalFound) {
                                    // Multiple decimal points in a single number,
                                    // this is an invalid number format.
                                    // Stop parsing this number here. The remaining '.' will be tokenized separately
                                    // or treated as an unknown character.
                                    break;
                                }
                                numBuilder.append(current);
                                decimalFound = true;
                            } else {
                                break; // Not a digit or decimal, end of number token
                            }
                            i++;
                        }
                        tokens.add(numBuilder.toString());
                        continue; // Done with number, proceed to next token
                    }


                    // 3. Operators (multi-character first, then single-character)
                    boolean matchedToken = false;
                    // Multi-character operators (e.g., "x^y")
                    for (String op : multiCharOperators) {
                        if (i + op.length() <= expression.length() && expression.substring(i, i + op.length()).equals(op)) {
                            tokens.add(op);
                            i += op.length();
                            matchedToken = true;
                            break;
                        }
                    }
                    if (matchedToken) {
                        continue;
                    }

                    // Single-character tokens (operators like '+', '-', '*', '/', parentheses '(', ')', and standalone '.')
                    if (singleCharTokens.contains(c)) {
                        tokens.add(String.valueOf(c));
                        i++;
                        continue;
                    }

                    // 4. Functions (e.g., "sin", "cos", "sqrt")
                    // Iterating through sorted keywords (longest first)
                    for (String funcName : sortedFunctionKeywords) {
                        if (i + funcName.length() <= expression.length() && expression.substring(i, i + funcName.length()).equals(funcName)) {
                            tokens.add(funcName);
                            i += funcName.length();
                            matchedToken = true;
                            break;
                        }
                    }
                    if (matchedToken) {
                        continue;
                    }

                    // 5. Unknown character
                    // If we reach here, the character is unrecognized.
                    // For robust production code, this would typically throw a SyntaxException.
                    // For this task, we add it as an "[UNKNOWN_CHAR:...]" token and advance
                    // to prevent an infinite loop.
                    // tokens.add("[UNKNOWN_CHAR:" + c + "]"); // Changed to throw for evaluation errors
                    throw new IllegalArgumentException("Unknown character in expression: '" + c + "' at position " + i);
                }
                return tokens;
            }

            /**
             * Task: Implement a method within `CalculatorLogic` to convert the infix token sequence to Reverse Polish Notation (RPN)
             * using the Shunting-Yard algorithm.
             *
             * @param infixTokens A List of String tokens representing the infix expression.
             * @return A List of String tokens representing the expression in RPN.
             * @throws IllegalArgumentException If the expression has mismatched parentheses or invalid syntax.
             */
            public static List<String> infixToRpn(List<String> infixTokens) throws IllegalArgumentException {
                List<String> output = new ArrayList<>();
                Stack<String> operatorStack = new Stack<>();

                // Define known functions for checking
                Set<String> functions = new HashSet<>(Arrays.asList("sin", "cos", "tan", "log", "ln", "sqrt"));

                // Flag to track if an operand is expected, useful for differentiating unary minus
                boolean expectOperand = true;

                for (String token : infixTokens) {
                    if (isNumber(token)) {
                        output.add(token);
                        expectOperand = false; // After a number, expect an operator or ')'
                    } else if (functions.contains(token)) {
                        operatorStack.push(token);
                        expectOperand = true; // After a function, expect an operand or '('
                    } else if (token.equals("(")) {
                        operatorStack.push(token);
                        expectOperand = true; // After '(', expect an operand or '-' (unary)
                    } else if (token.equals(")")) {
                        while (!operatorStack.isEmpty() && !operatorStack.peek().equals("(")) {
                            output.add(operatorStack.pop());
                        }
                        if (operatorStack.isEmpty()) {
                            throw new IllegalArgumentException("Mismatched parentheses: No matching left parenthesis.");
                        }
                        operatorStack.pop(); // Pop the left parenthesis
                        // After popping '(', if the top of the stack is a function, pop it to the output queue.
                        if (!operatorStack.isEmpty() && functions.contains(operatorStack.peek())) {
                            output.add(operatorStack.pop()); // Pop function after its argument has been processed
                        }
                        expectOperand = false; // After ')', expect an operator
                    } else if (isOperator(token)) {
                        // Handle unary minus: if '-' and an operand is expected, prepend "0"
                        if (token.equals("-") && expectOperand) {
                            output.add("0"); // Convert " -X " to " 0 - X " in RPN
                        }

                        Operator o1 = Operator.fromSymbol(token);
                        if (o1 == Operator.NONE) {
                            throw new IllegalArgumentException("Unknown operator encountered: " + token);
                        }

                        while (!operatorStack.isEmpty()) {
                            String topOfStack = operatorStack.peek();

                            // Functions have higher precedence than binary operators
                            if (functions.contains(topOfStack)) {
                                output.add(operatorStack.pop());
                                continue; // Re-evaluate the while condition with the new top of stack
                            }

                            if (topOfStack.equals("(")) {
                                break; // Stop if left parenthesis encountered
                            }

                            Operator o2 = Operator.fromSymbol(topOfStack);
                            if (o2 == Operator.NONE) {
                                break; // Should not happen if tokens are well-formed.
                            }

                            // Shunting-Yard rule for operators:
                            // Pop o2 from stack to output if:
                            //   (o2 has greater precedence than o1) OR
                            //   (o2 has equal precedence to o1 AND o1 is left-associative)
                            if ((o2.getPrecedence() > o1.getPrecedence()) ||
                                (o2.getPrecedence() == o1.getPrecedence() && o1.isLeftAssociative())) {
                                output.add(operatorStack.pop());
                            } else {
                                break; // Stop if o1 has higher precedence or o1 is right-associative and o2 has equal precedence
                            }
                        }
                        operatorStack.push(token);
                        expectOperand = true; // After an operator, expect an operand
                    } else {
                        throw new IllegalArgumentException("Unrecognized token in infix expression: " + token);
                    }
                }

                // Pop any remaining operators from the stack to the output
                while (!operatorStack.isEmpty()) {
                    String topOfStack = operatorStack.pop();
                    if (topOfStack.equals("(")) { // If left parenthesis remains, it's unmatched.
                        throw new IllegalArgumentException("Mismatched parentheses: Unmatched left parenthesis on stack.");
                    }
                    output.add(topOfStack);
                }

                return output;
            }

            /**
             * Task: Implement a method within `CalculatorLogic` to evaluate the RPN token sequence and return the calculated result.
             *
             * @param rpnTokens A List of String tokens representing the expression in RPN.
             * @return The calculated double result.
             * @throws IllegalArgumentException If the RPN expression is invalid (e.g., insufficient operands, division by zero).
             */
            public static double evaluateRpn(List<String> rpnTokens) throws IllegalArgumentException {
                Stack<Double> stack = new Stack<>();
                Set<String> functions = new HashSet<>(Arrays.asList("sin", "cos", "tan", "log", "ln", "sqrt"));

                for (String token : rpnTokens) {
                    if (isNumber(token)) {
                        stack.push(Double.parseDouble(token));
                    } else if (functions.contains(token)) {
                        if (stack.isEmpty()) {
                            throw new IllegalArgumentException("RPN evaluation error: Insufficient operands for function " + token);
                        }
                        double operand = stack.pop();
                        double result;
                        try {
                            switch (token) {
                                case "sin": result = Math.sin(Math.toRadians(operand)); break;
                                case "cos": result = Math.cos(Math.toRadians(operand)); break;
                                case "tan":
                                    // Check for tangents at 90, 270, etc. (odd multiples of pi/2)
                                    if (Math.abs(Math.cos(Math.toRadians(operand))) < 1e-9) { // Check if cos is ~0
                                        throw new ArithmeticException("Undefined (tan 90/270)");
                                    }
                                    result = Math.tan(Math.toRadians(operand)); break;
                                case "log":
                                    if (operand <= 0) throw new ArithmeticException("Invalid input for log (must be > 0)");
                                    result = Math.log10(operand); break;
                                case "ln":
                                    if (operand <= 0) throw new ArithmeticException("Invalid input for ln (must be > 0)");
                                    result = Math.log(operand); break;
                                case "sqrt":
                                    if (operand < 0) throw new ArithmeticException("Invalid input for sqrt (must be >= 0)");
                                    result = Math.sqrt(operand); break;
                                default:
                                    throw new IllegalArgumentException("Unknown function: " + token);
                            }
                        } catch (ArithmeticException e) {
                            throw new IllegalArgumentException("Arithmetic error during function " + token + ": " + e.getMessage());
                        }
                        stack.push(result);
                    } else if (isOperator(token)) { // Binary operator
                        if (stack.size() < 2) {
                            throw new IllegalArgumentException("RPN evaluation error: Insufficient operands for operator " + token);
                        }
                        double operand2 = stack.pop();
                        double operand1 = stack.pop();
                        double result;
                        try {
                            switch (token) {
                                case "+": result = operand1 + operand2; break;
                                case "-": result = operand1 - operand2; break;
                                case "*": result = operand1 * operand2; break;
                                case "/":
                                    if (operand2 == 0) throw new ArithmeticException("Division by zero");
                                    result = operand1 / operand2;
                                    break;
                                case "x^y": result = Math.pow(operand1, operand2); break;
                                default:
                                    throw new IllegalArgumentException("Unknown operator: " + token);
                            }
                        } catch (ArithmeticException e) {
                            throw new IllegalArgumentException("Arithmetic error during operation " + token + ": " + e.getMessage());
                        }
                        stack.push(result);
                    } else {
                        throw new IllegalArgumentException("Unknown token type in RPN: " + token);
                    }
                }

                if (stack.size() != 1) {
                    throw new IllegalArgumentException("RPN evaluation error: Invalid expression, expected one result, found " + stack.size() + " elements on stack.");
                }
                return stack.pop();
            }

            // Helper methods for token type checking
            private static boolean isNumber(String token) {
                try {
                    Double.parseDouble(token);
                    return true;
                } catch (NumberFormatException e) {
                    return false;
                }
            }

            private static boolean isOperator(String token) {
                // Check against known binary operators defined in the Operator enum
                return Operator.fromSymbol(token) != Operator.NONE;
            }

        } // End of CalculatorLogic class

        /**
         * Static nested class named HistoryManager to handle persistence of calculation history.
         */
        public static class HistoryManager {
            private static final String HISTORY_FILE_NAME = "calculator_history.txt";
            private static List<String> historyEntries = new ArrayList<>();

            /**
             * Loads calculation history from the specified file.
             * This method implements the task requirement to read history entries from the specified text file
             * into the internal list.
             */
            public static void loadHistory() {
                historyEntries.clear(); // Clear current in-memory history before loading
                try (BufferedReader reader = new BufferedReader(new FileReader(HISTORY_FILE_NAME))) {
                    historyEntries = reader.lines().collect(Collectors.toCollection(ArrayList::new));
                    System.out.println("History loaded successfully from " + HISTORY_FILE_NAME);
                } catch (IOException e) {
                    System.err.println("Could not load history from " + HISTORY_FILE_NAME + ". Starting with empty history. Error: " + e.getMessage());
                    // File might not exist yet, or other I/O error. This is fine, just start fresh.
                }
            }

            /**
             * Saves the current calculation history to the specified file.
             */
            public static void saveHistory() {
                try (BufferedWriter writer = new BufferedWriter(new FileWriter(HISTORY_FILE_NAME))) {
                    for (String entry : historyEntries) {
                        writer.write(entry);
                        writer.newLine();
                    }
                    System.out.println("History saved successfully to " + HISTORY_FILE_NAME);
                } catch (IOException e) {
                    System.err.println("Error saving history to " + HISTORY_FILE_NAME + ": " + e.getMessage());
                }
            }

            /**
             * Adds a new calculation entry to the history and persists it.
             * The entry will be formatted as "expression = result".
             *
             * @param expression The original expression.
             * @param result     The calculated result.
             */
            public static void addEntry(String expression, String result) {
                String entry = expression + " = " + result;
                historyEntries.add(entry);
                saveHistory(); // Save immediately after adding
            }

            /**
             * Returns an unmodifiable list of the current calculation history.
             *
             * @return A List of String, where each string is a history entry.
             */
            public static List<String> getHistory() {
                return Collections.unmodifiableList(historyEntries);
            }

            /**
             * Clears all calculation history entries and deletes the history file.
             */
            public static void clearHistory() {
                historyEntries.clear();
                // Also attempt to delete the file
                File historyFile = new File(HISTORY_FILE_NAME);
                if (historyFile.exists()) {
                    if (historyFile.delete()) {
                        System.out.println("History file '" + HISTORY_FILE_NAME + "' cleared and deleted.");
                    } else {
                        System.err.println("Failed to delete history file '" + HISTORY_FILE_NAME + "'.");
                    }
                } else {
                    System.out.println("History file '" + HISTORY_FILE_NAME + "' does not exist, nothing to clear.");
                }
                saveHistory(); // Re-save (effectively creating an empty file if it was deleted)
            }

            /**
             * Writes the entire calculation history list to the specified text file.
             *
             * @param fileName The path to the file where the history should be written.
             */
            public static void writeHistoryToFile(String fileName) {
                try (BufferedWriter writer = new BufferedWriter(new FileWriter(fileName))) {
                    for (String entry : historyEntries) {
                        writer.write(entry);
                        writer.newLine();
                    }
                    System.out.println("History successfully written to " + fileName);
                } catch (IOException e) {
                    System.err.println("Error writing history to " + fileName + ": " + e.getMessage());
                }
            }
        }


        // Inner class for the shared ActionListener
        private class ButtonActionListener implements ActionListener {
            @Override
            public void actionPerformed(ActionEvent e) {
                // Get the button that was clicked
                JButton sourceButton = (JButton) e.getSource();
                // Get the text of the button
                String buttonText = sourceButton.getText();

                // Delegate the action to CalculatorLogic
                switch (buttonText) {
                    case "0": case "1": case "2": case "3": case "4":
                    case "5": case "6": case "7": case "8": case "9":
                        CalculatorLogic.appendDigit(buttonText);
                        break;
                    case ".":
                        CalculatorLogic.appendDecimal();
                        break;
                    case "+": case "-": case "*": case "/":
                        CalculatorLogic.processOperator(buttonText); // Basic operators
                        break;
                    case "x^y": // The dedicated power button
                        CalculatorLogic.processPower();
                        break;
                    case "=":
                        // TASK UPDATE: Call the new RPN evaluation method
                        CalculatorLogic.evaluateExpressionFromDisplay();
                        break;
                    case "C":
                        CalculatorLogic.clear();
                        break;
                    case "sin": case "cos": case "tan": case "log":
                    case "ln": case "sqrt":
                        // Calls the modified processScientificFunction to append "func(" and set caret.
                        CalculatorLogic.processScientificFunction(buttonText);
                        break;
                    case "(": // NEW: Handle left parenthesis
                    case ")": // NEW: Handle right parenthesis
                        CalculatorLogic.appendToDisplay(buttonText);
                        break;
                    case "History": // NEW: Handle History button
                        showHistoryDialog();
                        break;
                    default:
                        // Handle any other buttons or unknown actions if necessary
                        break;
                }
            }
        }

        // Inner class for the KeyListener
        private class CalculatorKeyListener implements KeyListener {
            // Note: The KeyListener will use string representation for operators, which `parseInfixExpression` must handle.
            // 'x^y' is the multi-char operator. For keyboard, '^' is the typical input.
            // We'll map '^' key to "x^y" for consistency with the `Operator` enum.
            private final String ALLOWED_DIGITS = "0123456789";
            private final Set<Character> ALLOWED_SINGLE_CHAR_TOKENS = new HashSet<>(Arrays.asList('+', '-', '*', '/', '(', ')', '^'));

            @Override
            public void keyTyped(KeyEvent e) {
                char keyChar = e.getKeyChar();

                if (ALLOWED_DIGITS.indexOf(keyChar) != -1) {
                    CalculatorLogic.appendDigit(String.valueOf(keyChar));
                    e.consume(); // Consume to prevent default JTextArea processing
                } else if (ALLOWED_SINGLE_CHAR_TOKENS.contains(keyChar)) {
                    if (keyChar == '^') { // Map '^' key to "x^y" for the power operator
                        CalculatorLogic.processPower(); // This will internally call processOperator("x^y")
                    } else if (keyChar == '(' || keyChar == ')') {
                        CalculatorLogic.appendToDisplay(String.valueOf(keyChar)); // Direct append for parentheses
                    } else {
                        CalculatorLogic.processOperator(String.valueOf(keyChar)); // Use processOperator for other single-char operators
                    }
                    e.consume();
                }
                else if (keyChar == '.') {
                    CalculatorLogic.appendDecimal();
                    e.consume();
                } else if (keyChar == '=' || keyChar == KeyEvent.VK_ENTER) { // Handle Enter key as '='
                    // TASK UPDATE: Call the new RPN evaluation method
                    CalculatorLogic.evaluateExpressionFromDisplay();
                    e.consume();
                } else if (keyChar == 'c' || keyChar == 'C' || keyChar == KeyEvent.VK_ESCAPE) { // 'C' or ESC for clear
                    CalculatorLogic.clear();
                    e.consume();
                }
                // Scientific functions (sin, cos etc.) are generally not mapped to single key-typed events.
            }

            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_BACK_SPACE) {
                    CalculatorLogic.backspace();
                    e.consume(); // Consume to prevent default JTextArea backspace behavior
                } else if (e.getKeyCode() == KeyEvent.VK_DELETE) {
                    CalculatorLogic.deleteAtCaret(); // Handle DELETE key to delete character at caret
                    e.consume(); // Consume to prevent default JTextArea delete behavior
                }
                // Arrow keys (VK_LEFT, VK_RIGHT, VK_UP, VK_DOWN) and other cursor movement keys
                // are *not* consumed by this KeyListener, allowing the default JTextArea
                // behavior for caret movement to function accurately.
                // No explicit code change is needed here as the default behavior is already desired.
            }

            @Override
            public void keyReleased(KeyEvent e) {
                // Not needed for this task, but must be implemented
            }
        }

        public CalculatorFrame() {
            // Set the title of the frame
            setTitle("Calculator");

            // Set the size of the frame (width, height)
            setSize(350, 500); // Adjusted size to better accommodate more components

            // Set the default close operation
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            // Set the layout for the JFrame's content pane to BorderLayout
            this.setLayout(new BorderLayout(5, 5)); // Add some gaps between regions

            // Initialize the JTextArea for displaying input and results
            displayArea = new JTextArea();
            // Ensure it is non-editable by direct typing but allows caret movement and selection.
            // All content changes will be driven by CalculatorLogic.
            displayArea.setEditable(true); // Changed to true to allow caret movement and insertion
            // Add a line wrapper so text wraps within the displayArea
            displayArea.setWrapStyleWord(true);
            displayArea.setLineWrap(true);
            displayArea.setFont(displayArea.getFont().deriveFont(24f)); // Make font larger for display
            displayArea.setFocusTraversalKeysEnabled(false); // Disable TAB key for focus traversal in JTextArea

            // Add the KeyListener to the displayArea
            displayArea.addKeyListener(new CalculatorKeyListener());


            // Add the JTextArea to the frame's content pane.
            // Placing it in the NORTH position is common for a display area in a calculator.
            this.getContentPane().add(displayArea, BorderLayout.NORTH);

            // --- Create separate JPanels for organizing different button groups ---

            // 1. Panel for Numbers (0-9, decimal)
            JPanel numbersPanel = new JPanel();
            // Use GridLayout for a standard number pad arrangement (4 rows, 3 columns)
            numbersPanel.setLayout(new GridLayout(4, 3, 5, 5)); // 4 rows, 3 columns, with 5px gaps

            // Initialize and add number buttons
            button7 = new JButton("7"); numbersPanel.add(button7);
            button8 = new JButton("8"); numbersPanel.add(button8);
            button9 = new JButton("9"); numbersPanel.add(button9);
            button4 = new JButton("4"); numbersPanel.add(button4);
            button5 = new JButton("5"); numbersPanel.add(button5);
            button6 = new JButton("6"); numbersPanel.add(button6);
            button1 = new JButton("1"); numbersPanel.add(button1);
            button2 = new JButton("2"); numbersPanel.add(button2);
            button3 = new JButton("3"); numbersPanel.add(button3);
            numbersPanel.add(new JPanel()); // Placeholder to shift 0 to center bottom
            button0 = new JButton("0"); numbersPanel.add(button0);
            buttonDecimal = new JButton("."); numbersPanel.add(buttonDecimal);

            // 2. Panel for Basic Operators (+, -, *, /, =, C)
            JPanel basicOperatorsPanel = new JPanel();
            // Use GridLayout for a vertical stack of operators
            basicOperatorsPanel.setLayout(new GridLayout(6, 1, 5, 5)); // 6 rows, 1 column, with 5px gaps

            // Initialize and add basic operator buttons
            buttonDivide = new JButton("/"); basicOperatorsPanel.add(buttonDivide);
            buttonMultiply = new JButton("*"); basicOperatorsPanel.add(buttonMultiply);
            buttonSubtract = new JButton("-"); basicOperatorsPanel.add(buttonSubtract);
            buttonAdd = new JButton("+"); basicOperatorsPanel.add(buttonAdd);
            buttonEquals = new JButton("="); basicOperatorsPanel.add(buttonEquals); // Already present in original code
            buttonClear = new JButton("C"); basicOperatorsPanel.add(buttonClear);   // Already present in original code

            // 3. Panel for Scientific Functions (e.g., sin, cos, tan, log, sqrt) AND Parentheses (NEWLY ADDED)
            JPanel scientificFunctionsPanel = new JPanel();
            // Use GridLayout for a vertical stack of scientific functions. Adjusted to 9 rows for 7 functions + 2 parentheses.
            scientificFunctionsPanel.setLayout(new GridLayout(9, 1, 5, 5)); // 9 rows, 1 column, with 5px gaps

            // Initialize and add parentheses buttons (NEWLY ADDED)
            buttonLeftParenthesis = new JButton("("); scientificFunctionsPanel.add(buttonLeftParenthesis);
            buttonRightParenthesis = new JButton(")"); scientificFunctionsPanel.add(buttonRightParenthesis);

            // Initialize and add scientific function buttons
            buttonSin = new JButton("sin"); scientificFunctionsPanel.add(buttonSin);
            buttonCos = new JButton("cos"); scientificFunctionsPanel.add(buttonCos);
            buttonTan = new JButton("tan"); scientificFunctionsPanel.add(buttonTan);
            buttonLog = new JButton("log"); scientificFunctionsPanel.add(buttonLog);
            buttonLn = new JButton("ln");  scientificFunctionsPanel.add(buttonLn);
            buttonSqrt = new JButton("sqrt"); scientificFunctionsPanel.add(buttonSqrt);
            buttonPower = new JButton("x^y"); scientificFunctionsPanel.add(buttonPower);


            // --- Organize the JPanels within the main frame ---
            // Create a main container panel for all buttons to be placed in the CENTER of the frame.
            JPanel buttonContainerPanel = new JPanel();
            buttonContainerPanel.setLayout(new BorderLayout(5, 5)); // Use BorderLayout for overall button layout

            // Place the scientific functions and parentheses panel on the WEST side
            buttonContainerPanel.add(scientificFunctionsPanel, BorderLayout.WEST);

            // Create an inner panel to hold the numbers and basic operators side-by-side
            JPanel numbersAndBasicOpsPanel = new JPanel();
            numbersAndBasicOpsPanel.setLayout(new BorderLayout(5, 5));

            // Place the numbers panel in the CENTER of this inner panel
            numbersAndBasicOpsPanel.add(numbersPanel, BorderLayout.CENTER);
            // Place the basic operators panel on the EAST of this inner panel
            numbersAndBasicOpsPanel.add(basicOperatorsPanel, BorderLayout.EAST);

            // Add the numbers and basic operators panel to the CENTER of the main button container
            buttonContainerPanel.add(numbersAndBasicOpsPanel, BorderLayout.CENTER);

            // Add the main button container panel to the JFrame's content pane (CENTER region)
            this.getContentPane().add(buttonContainerPanel, BorderLayout.CENTER);

            // --- NEW: Panel for control buttons (including History) ---
            JPanel controlPanel = new JPanel();
            controlPanel.setLayout(new GridLayout(1, 1, 5, 5)); // One row, one column for just history button

            // Initialize History button
            buttonHistory = new JButton("History");
            controlPanel.add(buttonHistory);

            // Add control panel to the SOUTH of the main frame
            this.getContentPane().add(controlPanel, BorderLayout.SOUTH);

            // Initialize historyList and its model
            historyListModel = new DefaultListModel<>();
            historyList = new JList<>(historyListModel);
            historyList.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
            historyList.setLayoutOrientation(JList.VERTICAL);
            historyList.setVisibleRowCount(-1); // Show all items

            // --- Add the shared ActionListener to buttons ---
            ButtonActionListener sharedListener = new ButtonActionListener();

            // Add to number buttons
            button0.addActionListener(sharedListener);
            button1.addActionListener(sharedListener);
            button2.addActionListener(sharedListener);
            button3.addActionListener(sharedListener);
            button4.addActionListener(sharedListener);
            button5.addActionListener(sharedListener);
            button6.addActionListener(sharedListener);
            button7.addActionListener(sharedListener);
            button8.addActionListener(sharedListener);
            button9.addActionListener(sharedListener);
            buttonDecimal.addActionListener(sharedListener);

            // Add to basic operator buttons (including Equals and Clear as per the task)
            buttonAdd.addActionListener(sharedListener);
            buttonSubtract.addActionListener(sharedListener);
            buttonMultiply.addActionListener(sharedListener);
            buttonDivide.addActionListener(sharedListener);
            buttonEquals.addActionListener(sharedListener); // ADDED: Attach listener to Equals button
            buttonClear.addActionListener(sharedListener);  // ADDED: Attach listener to Clear button

            // Add to scientific function buttons and parentheses (NEWLY ADDED for parentheses)
            buttonSin.addActionListener(sharedListener);
            buttonCos.addActionListener(sharedListener);
            buttonTan.addActionListener(sharedListener);
            buttonLog.addActionListener(sharedListener);
            buttonLn.addActionListener(sharedListener);
            buttonSqrt.addActionListener(sharedListener);
            buttonPower.addActionListener(sharedListener);
            buttonLeftParenthesis.addActionListener(sharedListener); // NEW
            buttonRightParenthesis.addActionListener(sharedListener); // NEW

            // Add to History button (TASK ADDITION)
            buttonHistory.addActionListener(sharedListener);

            // Load history when the calculator frame is initialized (Task: called upon application startup)
            HistoryManager.loadHistory();

            // Make the frame visible
            setVisible(true);
        }

        // NEW METHOD: Displays the history dialog
        private void showHistoryDialog() {
            JDialog historyDialog = new JDialog(this, "Calculation History", true); // Modal dialog
            historyDialog.setSize(400, 300);
            historyDialog.setLayout(new BorderLayout());

            // Update the list model with current history entries
            historyListModel.clear();
            for (String entry : HistoryManager.getHistory()) {
                historyListModel.addElement(entry);
            }

            JScrollPane scrollPane = new JScrollPane(historyList);
            historyDialog.add(scrollPane, BorderLayout.CENTER);

            JPanel dialogControlPanel = new JPanel();
            JButton clearHistoryButton = new JButton("Clear History");
            JButton closeButton = new JButton("Close");

            clearHistoryButton.addActionListener(e -> {
                int confirm = JOptionPane.showConfirmDialog(historyDialog,
                        "Are you sure you want to clear all history?", "Clear History",
                        JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    HistoryManager.clearHistory();
                    historyListModel.clear(); // Update the displayed list
                }
            });

            closeButton.addActionListener(e -> historyDialog.dispose());

            dialogControlPanel.add(clearHistoryButton);
            dialogControlPanel.add(closeButton);
            historyDialog.add(dialogControlPanel, BorderLayout.SOUTH);

            historyDialog.setLocationRelativeTo(this); // Center dialog relative to main frame
            historyDialog.setVisible(true);
        }


        public static void main(String[] args) {
            // Create an instance of the CalculatorFrame
            new CalculatorFrame();
        }
    }
