import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.*;
import java.util.*;
import java.util.List;

public class ScientificCalculator extends JFrame {

    public static JTextField displayField;
    public static JLabel modeIndicatorLabel;
    public static JButton radDegButton;
    public static JTextArea historyArea;
    public static JButton retrieveHistoryButton;

    public static JButton button0, button1, button2, button3, button4, button5, button6, button7, button8, button9;
    public static JButton buttonPlus, buttonMinus, buttonMultiply, buttonDivide, buttonEquals, buttonDot, buttonClear, buttonBackspace;
    public static JButton buttonSin, buttonCos, buttonTan, buttonLog, buttonLn, buttonSqrt, buttonPower, buttonMod, buttonFact, buttonInverse;
    public static JButton buttonPi, buttonE, buttonOpenParen, buttonCloseParen;

    private static StringBuilder currentInput = new StringBuilder();
    private static boolean isRad = true;
    private static final String HISTORY_FILE = "calculator_history.txt";

    public ScientificCalculator() {
        setTitle("Scientific Calculator");
        setSize(500, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        displayField = new JTextField("0");
        displayField.setEditable(false);
        displayField.setFont(new Font("Arial", Font.PLAIN, 32));
        displayField.setHorizontalAlignment(JTextField.RIGHT);
        displayField.setBackground(Color.LIGHT_GRAY);
        add(displayField, BorderLayout.NORTH);

        JPanel mainPanel = new JPanel(new BorderLayout());

        modeIndicatorLabel = new JLabel("RAD");
        modeIndicatorLabel.setFont(new Font("Arial", Font.BOLD, 16));
        modeIndicatorLabel.setHorizontalAlignment(JLabel.CENTER);
        JPanel topIndicatorPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topIndicatorPanel.add(modeIndicatorLabel);
        mainPanel.add(topIndicatorPanel, BorderLayout.NORTH);

        JPanel buttonPanel = new JPanel();
        buttonPanel.setLayout(new GridLayout(8, 5, 5, 5));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        Font buttonFont = new Font("Arial", Font.PLAIN, 20);

        buttonFact = new JButton("x!");
        buttonPower = new JButton("^");
        buttonMod = new JButton("%");
        buttonInverse = new JButton("1/x");
        buttonClear = new JButton("C");
        buttonBackspace = new JButton("DEL");
        buttonLn = new JButton("ln");
        buttonLog = new JButton("log");
        buttonSqrt = new JButton("sqrt");
        buttonDivide = new JButton("/");
        buttonSin = new JButton("sin");
        buttonCos = new JButton("cos");
        buttonTan = new JButton("tan");
        buttonMultiply = new JButton("*");
        buttonMinus = new JButton("-");
        buttonPlus = new JButton("+");
        buttonEquals = new JButton("=");
        buttonDot = new JButton(".");
        buttonPi = new JButton("PI");
        buttonE = new JButton("e");
        buttonOpenParen = new JButton("(");
        buttonCloseParen = new JButton(")");
        radDegButton = new JButton("RAD/DEG");

        button7 = new JButton("7");
        button8 = new JButton("8");
        button9 = new JButton("9");
        button4 = new JButton("4");
        button5 = new JButton("5");
        button6 = new JButton("6");
        button1 = new JButton("1");
        button2 = new JButton("2");
        button3 = new JButton("3");
        button0 = new JButton("0");

        JButton[] buttons = {
            buttonFact, buttonPower, buttonMod, buttonInverse, buttonClear,
            buttonBackspace, buttonLn, buttonLog, buttonSqrt, buttonDivide,
            buttonSin, buttonCos, buttonTan, buttonMultiply, buttonMinus,
            button7, button8, button9, buttonPlus, buttonPi,
            button4, button5, button6, buttonE, buttonOpenParen,
            button1, button2, button3, buttonCloseParen,
            radDegButton, button0, buttonDot, buttonEquals
        };
        
        buttonPanel.add(buttonFact);
        buttonPanel.add(buttonPower);
        buttonPanel.add(buttonMod);
        buttonPanel.add(buttonInverse);
        buttonPanel.add(buttonClear);

        buttonPanel.add(buttonBackspace);
        buttonPanel.add(buttonLn);
        buttonPanel.add(buttonLog);
        buttonPanel.add(buttonSqrt);
        buttonPanel.add(buttonDivide);
        
        buttonPanel.add(buttonSin);
        buttonPanel.add(buttonCos);
        buttonPanel.add(buttonTan);
        buttonPanel.add(buttonMultiply);
        buttonPanel.add(buttonMinus);

        buttonPanel.add(button7);
        buttonPanel.add(button8);
        buttonPanel.add(button9);
        buttonPanel.add(buttonPlus);
        buttonPanel.add(buttonPi);
        
        buttonPanel.add(button4);
        buttonPanel.add(button5);
        buttonPanel.add(button6);
        buttonPanel.add(buttonE);
        buttonPanel.add(buttonOpenParen);
        
        buttonPanel.add(button1);
        buttonPanel.add(button2);
        buttonPanel.add(button3);
        buttonPanel.add(buttonCloseParen);
        buttonPanel.add(radDegButton);

        buttonPanel.add(new JPanel()); // Empty for layout
        buttonPanel.add(button0);
        buttonPanel.add(buttonDot);
        buttonPanel.add(buttonEquals);
        buttonPanel.add(new JPanel()); // Empty for layout


        for (JButton btn : buttons) {
            btn.setFont(buttonFont);
            btn.addActionListener(this::handleButtonClick);
        }

        mainPanel.add(buttonPanel, BorderLayout.CENTER);

        JPanel historyPanel = new JPanel(new BorderLayout());
        historyArea = new JTextArea(10, 40);
        historyArea.setEditable(false);
        historyArea.setFont(new Font("Arial", Font.PLAIN, 16));
        JScrollPane scrollPane = new JScrollPane(historyArea);
        historyPanel.add(scrollPane, BorderLayout.CENTER);

        retrieveHistoryButton = new JButton("Retrieve History");
        retrieveHistoryButton.setFont(buttonFont);
        retrieveHistoryButton.addActionListener(this::handleButtonClick);
        historyPanel.add(retrieveHistoryButton, BorderLayout.SOUTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, mainPanel, historyPanel);
        splitPane.setResizeWeight(0.7);
        add(splitPane, BorderLayout.CENTER);

        setVisible(true);
    }

    private void handleButtonClick(ActionEvent e) {
        String command = e.getActionCommand();

        switch (command) {
            case "0": case "1": case "2": case "3": case "4": case "5": case "6": case "7": case "8": case "9":
            case ".":
                if (currentInput.toString().equals("0") && !command.equals(".")) {
                    currentInput.setLength(0);
                }
                currentInput.append(command);
                break;
            case "+": case "-": case "*": case "/": case "%": case "^":
                if (currentInput.length() > 0) {
                    char lastChar = currentInput.charAt(currentInput.length() - 1);
                    if (lastChar == '+' || lastChar == '-' || lastChar == '*' || lastChar == '/' || lastChar == '%' || lastChar == '^') {
                        currentInput.setLength(currentInput.length() - 1);
                    }
                }
                currentInput.append(command);
                break;
            case "sin": case "cos": case "tan": case "log": case "ln": case "sqrt":
                if (currentInput.toString().equals("0")) {
                    currentInput.setLength(0);
                }
                currentInput.append(command).append("(");
                break;
            case "x!":
                if (currentInput.toString().equals("0")) {
                    currentInput.setLength(0);
                }
                currentInput.append("fact(");
                break;
            case "1/x":
                if (!currentInput.toString().equals("0") && currentInput.length() > 0) {
                    currentInput.insert(0, "1/(").append(")");
                } else {
                    currentInput.setLength(0);
                    currentInput.append("1/(");
                }
                break;
            case "PI":
                if (currentInput.toString().equals("0")) {
                    currentInput.setLength(0);
                }
                currentInput.append(String.valueOf(Math.PI));
                break;
            case "e":
                if (currentInput.toString().equals("0")) {
                    currentInput.setLength(0);
                }
                currentInput.append(String.valueOf(Math.E));
                break;
            case "(":
            case ")":
                if (currentInput.toString().equals("0") && command.equals("(")) {
                    currentInput.setLength(0);
                }
                currentInput.append(command);
                break;
            case "C":
                currentInput.setLength(0);
                currentInput.append("0");
                break;
            case "DEL":
                if (currentInput.length() > 0 && !currentInput.toString().equals("0")) {
                    currentInput.setLength(currentInput.length() - 1);
                    if (currentInput.length() == 0) {
                        currentInput.append("0");
                    }
                }
                break;
            case "=":
                try {
                    String expression = currentInput.toString();
                    double result = evaluateExpression(expression);
                    String resultStr = formatResult(result);
                    displayField.setText(resultStr);
                    writeHistory(expression + " = " + resultStr);
                    currentInput.setLength(0);
                    currentInput.append(resultStr);
                } catch (Exception ex) {
                    displayField.setText("Error");
                    currentInput.setLength(0);
                    currentInput.append("0");
                }
                break;
            case "RAD/DEG":
                isRad = !isRad;
                modeIndicatorLabel.setText(isRad ? "RAD" : "DEG");
                break;
            case "Retrieve History":
                historyArea.setText(readHistory());
                break;
        }
        displayField.setText(currentInput.toString());
    }

    private String formatResult(double result) {
        if (result == (long) result) {
            return String.valueOf((long) result);
        } else {
            return String.valueOf(result);
        }
    }

    private void writeHistory(String entry) {
        try (FileWriter fw = new FileWriter(HISTORY_FILE, true);
             BufferedWriter bw = new BufferedWriter(fw);
             PrintWriter out = new PrintWriter(bw)) {
            out.println(entry);
        } catch (IOException e) {
            System.err.println("Error writing to history file: " + e.getMessage());
        }
    }

    private String readHistory() {
        StringBuilder historyContent = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new FileReader(HISTORY_FILE))) {
            String line;
            while ((line = br.readLine()) != null) {
                historyContent.append(line).append("\n");
            }
        } catch (IOException e) {
            System.err.println("Error reading history file: " + e.getMessage());
            return "No history found or error reading file.";
        }
        return historyContent.toString();
    }

    private double evaluateExpression(String expression) throws Exception {
        List<String> tokens = tokenize(expression);
        List<String> rpn = shuntingYard(tokens);
        return evaluateRPN(rpn);
    }

    private List<String> tokenize(String expression) throws IllegalArgumentException {
        List<String> tokens = new ArrayList<>();
        int i = 0;
        while (i < expression.length()) {
            char c = expression.charAt(i);

            if (Character.isDigit(c) || c == '.') {
                StringBuilder num = new StringBuilder();
                while (i < expression.length() && (Character.isDigit(expression.charAt(i)) || expression.charAt(i) == '.')) {
                    num.append(expression.charAt(i));
                    i++;
                }
                tokens.add(num.toString());
                continue;
            }

            if (c == '+' || c == '*' || c == '/' || c == '%' || c == '^' || c == '(' || c == ')') {
                tokens.add(String.valueOf(c));
                i++;
                continue;
            }
            
            if (c == '-') {
                if (i == 0 || tokens.isEmpty() || tokens.get(tokens.size() - 1).equals("(") || isOperator(tokens.get(tokens.size()-1))) {
                    tokens.add("0"); 
                    tokens.add("-"); 
                } else {
                    tokens.add("-"); 
                }
                i++;
                continue;
            }

            String remaining = expression.substring(i);
            if (remaining.startsWith("sin")) { tokens.add("sin"); i += 3; continue; }
            if (remaining.startsWith("cos")) { tokens.add("cos"); i += 3; continue; }
            if (remaining.startsWith("tan")) { tokens.add("tan"); i += 3; continue; }
            if (remaining.startsWith("log")) { tokens.add("log"); i += 3; continue; }
            if (remaining.startsWith("ln")) { tokens.add("ln"); i += 2; continue; }
            if (remaining.startsWith("sqrt")) { tokens.add("sqrt"); i += 4; continue; }
            if (remaining.startsWith("fact")) { tokens.add("fact"); i += 4; continue; }
            if (remaining.startsWith("PI")) { tokens.add("PI"); i += 2; continue; }
            if (remaining.startsWith("E")) { tokens.add("E"); i += 1; continue; }
            
            throw new IllegalArgumentException("Unknown character in expression: " + c);
        }
        return tokens;
    }

    private List<String> shuntingYard(List<String> tokens) throws Exception {
        List<String> outputQueue = new ArrayList<>();
        Stack<String> operatorStack = new Stack<>();

        for (String token : tokens) {
            if (isNumeric(token)) {
                outputQueue.add(token);
            } else if (isFunction(token) || token.equals("PI") || token.equals("E")) {
                operatorStack.push(token);
            } else if (isOperator(token)) {
                while (!operatorStack.isEmpty() && isOperator(operatorStack.peek()) &&
                       ((isLeftAssociative(token) && precedence(token) <= precedence(operatorStack.peek())) ||
                        (!isLeftAssociative(token) && precedence(token) < precedence(operatorStack.peek())))
                       && !operatorStack.peek().equals("(")) {
                    outputQueue.add(operatorStack.pop());
                }
                operatorStack.push(token);
            } else if (token.equals("(")) {
                operatorStack.push(token);
            } else if (token.equals(")")) {
                while (!operatorStack.isEmpty() && !operatorStack.peek().equals("(")) {
                    outputQueue.add(operatorStack.pop());
                }
                if (operatorStack.isEmpty()) {
                    throw new Exception("Mismatched parentheses.");
                }
                operatorStack.pop();
                if (!operatorStack.isEmpty() && isFunction(operatorStack.peek())) {
                    outputQueue.add(operatorStack.pop());
                }
            }
        }

        while (!operatorStack.isEmpty()) {
            String op = operatorStack.pop();
            if (op.equals("(") || op.equals(")")) {
                throw new Exception("Mismatched parentheses.");
            }
            outputQueue.add(op);
        }
        return outputQueue;
    }

    private double evaluateRPN(List<String> rpnTokens) throws Exception {
        Stack<Double> valueStack = new Stack<>();

        for (String token : rpnTokens) {
            if (isNumeric(token)) {
                valueStack.push(Double.parseDouble(token));
            } else if (token.equals("PI")) {
                valueStack.push(Math.PI);
            } else if (token.equals("E")) {
                valueStack.push(Math.E);
            } else if (isOperator(token)) {
                if (valueStack.size() < 2) throw new Exception("Invalid expression for operator: " + token);
                double b = valueStack.pop();
                double a = valueStack.pop();
                switch (token) {
                    case "+": valueStack.push(a + b); break;
                    case "-": valueStack.push(a - b); break;
                    case "*": valueStack.push(a * b); break;
                    case "/": 
                        if (b == 0) throw new Exception("Division by zero");
                        valueStack.push(a / b); break;
                    case "%": valueStack.push(a % b); break;
                    case "^": valueStack.push(Math.pow(a, b)); break;
                }
            } else if (isFunction(token)) {
                if (valueStack.isEmpty()) throw new Exception("Invalid expression for function: " + token);
                double arg = valueStack.pop();
                double result;
                switch (token) {
                    case "sin": result = isRad ? Math.sin(arg) : Math.sin(Math.toRadians(arg)); break;
                    case "cos": result = isRad ? Math.cos(arg) : Math.cos(Math.toRadians(arg)); break;
                    case "tan": 
                        if (Math.abs(Math.cos(isRad ? arg : Math.toRadians(arg))) < 1e-9) throw new Exception("Tan undefined for angle");
                        result = isRad ? Math.tan(arg) : Math.tan(Math.toRadians(arg)); 
                        break;
                    case "log": 
                        if (arg <= 0) throw new Exception("Logarithm of non-positive number");
                        result = Math.log10(arg); 
                        break;
                    case "ln": 
                        if (arg <= 0) throw new Exception("Natural logarithm of non-positive number");
                        result = Math.log(arg); 
                        break;
                    case "sqrt": 
                        if (arg < 0) throw new Exception("Square root of negative number");
                        result = Math.sqrt(arg); break;
                    case "fact": result = factorial(arg); break;
                    default: throw new Exception("Unknown function: " + token);
                }
                valueStack.push(result);
            }
        }
        if (valueStack.size() != 1) throw new Exception("Invalid expression.");
        return valueStack.pop();
    }

    private boolean isNumeric(String str) {
        try {
            Double.parseDouble(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private boolean isOperator(String token) {
        return token.matches("[+\\-*/%^]");
    }

    private boolean isFunction(String token) {
        return token.equals("sin") || token.equals("cos") || token.equals("tan") ||
               token.equals("log") || token.equals("ln") || token.equals("sqrt") || token.equals("fact");
    }

    private int precedence(String operator) {
        switch (operator) {
            case "+": case "-": return 1;
            case "*": case "/": case "%": return 2;
            case "^": return 3;
            default: return 0;
        }
    }

    private boolean isLeftAssociative(String operator) {
        switch (operator) {
            case "+": case "-": case "*": case "/": case "%": return true;
            case "^": return false; 
            default: return true;
        }
    }

    private double factorial(double n) throws Exception {
        if (n < 0 || n != Math.floor(n)) {
            throw new Exception("Factorial undefined for non-natural numbers.");
        }
        if (n == 0) return 1;
        double res = 1;
        for (int i = 1; i <= n; i++) {
            res *= i;
        }
        return res;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ScientificCalculator::new);
    }
}
