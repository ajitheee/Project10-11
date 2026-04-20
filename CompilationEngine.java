import java.io.*;
import java.util.*;

public class CompilationEngine {
    private final JackTokenizer tokenizer;
    private final BufferedWriter writer;

    public CompilationEngine(File inputFile, File outputFile) throws IOException {
        tokenizer = new JackTokenizer(inputFile);
        writer = new BufferedWriter(new FileWriter(outputFile));
        tokenizer.advance();
    }

    public void compileClass() throws IOException {
        writeOpen("class");
        writeToken(); // class
        writeToken(); // className
        writeToken(); // {

        while (tokenizer.token().equals("static") || tokenizer.token().equals("field")) {
            compileClassVarDec();
        }

        while (tokenizer.token().equals("constructor") || tokenizer.token().equals("function") || tokenizer.token().equals("method")) {
            compileSubroutine();
        }

        writeToken(); // }
        writeClose("class");
        writer.close();
    }

    private void compileClassVarDec() throws IOException {
        writeOpen("classVarDec");
        writeToken(); // static|field
        writeToken(); // type
        writeToken(); // varName
        while (tokenizer.token().equals(",")) {
            writeToken();
            writeToken();
        }
        writeToken(); // ;
        writeClose("classVarDec");
    }

    private void compileSubroutine() throws IOException {
        writeOpen("subroutineDec");
        writeToken(); // constructor|function|method
        writeToken(); // return type
        writeToken(); // name
        writeToken(); // (
        compileParameterList();
        writeToken(); // )
        compileSubroutineBody();
        writeClose("subroutineDec");
    }

    private void compileParameterList() throws IOException {
        writeOpen("parameterList");
        if (!tokenizer.token().equals(")")) {
            writeToken();
            writeToken();
            while (tokenizer.token().equals(",")) {
                writeToken();
                writeToken();
                writeToken();
            }
        }
        writeClose("parameterList");
    }

    private void compileSubroutineBody() throws IOException {
        writeOpen("subroutineBody");
        writeToken(); // {
        while (tokenizer.token().equals("var")) {
            compileVarDec();
        }
        compileStatements();
        writeToken(); // }
        writeClose("subroutineBody");
    }

    private void compileVarDec() throws IOException {
        writeOpen("varDec");
        writeToken(); // var
        writeToken(); // type
        writeToken(); // varName
        while (tokenizer.token().equals(",")) {
            writeToken();
            writeToken();
        }
        writeToken(); // ;
        writeClose("varDec");
    }

    private void compileStatements() throws IOException {
        writeOpen("statements");
        while (Set.of("let", "if", "while", "do", "return").contains(tokenizer.token())) {
            switch (tokenizer.token()) {
                case "let" -> compileLet();
                case "if" -> compileIf();
                case "while" -> compileWhile();
                case "do" -> compileDo();
                case "return" -> compileReturn();
            }
        }
        writeClose("statements");
    }

    private void compileLet() throws IOException {
        writeOpen("letStatement");
        writeToken(); // let
        writeToken(); // varName
        if (tokenizer.token().equals("[")) {
            writeToken();
            compileExpression();
            writeToken(); // ]
        }
        writeToken(); // =
        compileExpression();
        writeToken(); // ;
        writeClose("letStatement");
    }

    private void compileIf() throws IOException {
        writeOpen("ifStatement");
        writeToken(); // if
        writeToken(); // (
        compileExpression();
        writeToken(); // )
        writeToken(); // {
        compileStatements();
        writeToken(); // }
        if (tokenizer.token().equals("else")) {
            writeToken();
            writeToken(); // {
            compileStatements();
            writeToken(); // }
        }
        writeClose("ifStatement");
    }

    private void compileWhile() throws IOException {
        writeOpen("whileStatement");
        writeToken();
        writeToken();
        compileExpression();
        writeToken();
        writeToken();
        compileStatements();
        writeToken();
        writeClose("whileStatement");
    }

    private void compileDo() throws IOException {
        writeOpen("doStatement");
        writeToken(); // do
        compileSubroutineCall();
        writeToken(); // ;
        writeClose("doStatement");
    }

    private void compileReturn() throws IOException {
        writeOpen("returnStatement");
        writeToken(); // return
        if (!tokenizer.token().equals(";")) {
            compileExpression();
        }
        writeToken(); // ;
        writeClose("returnStatement");
    }

    private void compileExpression() throws IOException {
        writeOpen("expression");
        compileTerm();
        while (Set.of("+", "-", "*", "/", "&", "|", "<", ">", "=").contains(tokenizer.token())) {
            writeToken();
            compileTerm();
        }
        writeClose("expression");
    }

    private void compileTerm() throws IOException {
        writeOpen("term");

        String tok = tokenizer.token();

        if (tokenizer.tokenType() == TokenType.INT_CONST ||
            tokenizer.tokenType() == TokenType.STRING_CONST ||
            tokenizer.tokenType() == TokenType.KEYWORD) {
            writeToken();
        } else if (tokenizer.tokenType() == TokenType.IDENTIFIER) {
            writeToken();
            if (tokenizer.token().equals("[")) {
                writeToken();
                compileExpression();
                writeToken();
            } else if (tokenizer.token().equals("(") || tokenizer.token().equals(".")) {
                compileSubroutineCallRest();
            }
        } else if (tok.equals("(")) {
            writeToken();
            compileExpression();
            writeToken();
        } else if (tok.equals("-") || tok.equals("~")) {
            writeToken();
            compileTerm();
        }

        writeClose("term");
    }

    private void compileExpressionList() throws IOException {
        writeOpen("expressionList");
        if (!tokenizer.token().equals(")")) {
            compileExpression();
            while (tokenizer.token().equals(",")) {
                writeToken();
                compileExpression();
            }
        }
        writeClose("expressionList");
    }

    private void compileSubroutineCall() throws IOException {
        writeToken(); // subroutineName or class/var
        compileSubroutineCallRest();
    }

    private void compileSubroutineCallRest() throws IOException {
        if (tokenizer.token().equals(".")) {
            writeToken();
            writeToken();
        }
        writeToken(); // (
        compileExpressionList();
        writeToken(); // )
    }

    private void writeToken() throws IOException {
        TokenType type = tokenizer.tokenType();
        String value;

        switch (type) {
            case KEYWORD -> value = tokenizer.keyword();
            case SYMBOL -> value = escape(String.valueOf(tokenizer.symbol()));
            case IDENTIFIER -> value = tokenizer.identifier();
            case INT_CONST -> value = String.valueOf(tokenizer.intVal());
            case STRING_CONST -> value = tokenizer.stringVal();
            default -> value = "";
        }

        String tag = switch (type) {
            case KEYWORD -> "keyword";
            case SYMBOL -> "symbol";
            case IDENTIFIER -> "identifier";
            case INT_CONST -> "integerConstant";
            case STRING_CONST -> "stringConstant";
        };

        writer.write("<" + tag + "> " + value + " </" + tag + ">\n");

        if (tokenizer.hasMoreTokens()) {
            tokenizer.advance();
        }
    }

    private String escape(String s) {
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    private void writeOpen(String tag) throws IOException {
        writer.write("<" + tag + ">\n");
    }

    private void writeClose(String tag) throws IOException {
        writer.write("</" + tag + ">\n");
    }
}