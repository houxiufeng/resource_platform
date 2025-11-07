package com.qunar.marketing.resource.platform.position.demo;

import com.google.common.collect.Lists;
import com.qunar.marketing.resource.platform.position.engine.enums.ConditionRelEnum;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

public class ExpressionTask {


    public static void main(String[] args) {
        mytest();
//        main1();


    }

    private static void mytest() {

        CrowdCondition crowdConditionGroup = new CrowdCondition();

        crowdConditionGroup.setRel("AND");


        CrowdCondition crowdConditionGroup1 = new CrowdCondition();

        CrowdCondition crowdCondition11 = new CrowdCondition();
        crowdCondition11.setCode("strategy1");
        CrowdCondition crowdCondition12 = new CrowdCondition();
        crowdCondition12.setCode("strategy2");

        crowdConditionGroup1.setRel("AND");
        crowdConditionGroup1.addCondition(crowdCondition11);
        crowdConditionGroup1.addCondition(crowdCondition12);

        CrowdCondition crowdConditionGroup2 = new CrowdCondition();

        CrowdCondition crowdCondition21 = new CrowdCondition();
        crowdCondition21.setCode("strategy3");
        CrowdCondition crowdCondition22 = new CrowdCondition();
        crowdCondition22.setCode("strategy4");

        crowdConditionGroup2.addCondition(crowdCondition21);
        crowdConditionGroup2.addCondition(crowdCondition22);


        crowdConditionGroup2.setRel("AND");

        crowdConditionGroup.addCondition(crowdConditionGroup1);
        crowdConditionGroup.addCondition(crowdConditionGroup2);

        List<String> content = getContent(crowdConditionGroup);
        test(content);

    }

//    private static String getContent(Condition conditionGroup) {
//        if (CollectionUtils.isEmpty(conditionGroup.getConditions())) {
//            return conditionGroup.getCode();
//        }
//        List<String> strings = new ArrayList<>();
//        for (Condition condition : conditionGroup.getConditions()) {
//            strings.add(getContent(condition));
//        }
//        return "(" + Joiner.on(conditionGroup.getRel()).join(strings) + ")";
//    }

    private static List<String> getContent(CrowdCondition crowdConditionGroup) {

        if (CollectionUtils.isEmpty(crowdConditionGroup.getCrowdConditions())) {
            return Lists.newArrayList(crowdConditionGroup.getCode());
        }
        List<String> strings = new ArrayList<>();
        String nowRel = crowdConditionGroup.getRel();

        boolean second = false;
        strings.add("(");
        for (CrowdCondition crowdCondition : crowdConditionGroup.getCrowdConditions()) {
            if (second) {
                strings.add(nowRel);
            }
            strings.addAll(getContent(crowdCondition));
            second = true;
        }
        strings.add(")");
        return strings;
    }

    public static int getPriority(String operator) {
        if (operator.equals(ConditionRelEnum.OR.getCode()) || operator.equals(ConditionRelEnum.AND.getCode())) {
            return 1;
        }
        return 0;
    }

    public static String infixToPostfix(List<String> rawExpression) {
        StringBuilder result = new StringBuilder();
        Stack<String> stack = new Stack<>();

        for (String ele : rawExpression) {
            if (ele.equals(ConditionRelEnum.AND.getCode()) || ele.equals(ConditionRelEnum.OR.getCode())) {
                while (!stack.isEmpty() && !stack.peek().equals("(") && getPriority(stack.peek()) >= getPriority(ele)) {
                    result.append("," + stack.pop());
                }
                stack.push(ele);
            } else if (ele.equals("(")) {
                stack.push(ele);
            } else if (ele.equals(")")) {
                while (!stack.isEmpty() && !stack.peek().equals("(")) {
                    result.append("," + stack.pop());
                }
                stack.pop(); // 弹出'('
            } else {
                result.append("," + ele);
            }
        }
        while (!stack.isEmpty()) {
            result.append(stack.pop());
        }

        return result.toString();
    }


    public static void main1() {
        List<String> contains = new ArrayList<>();
        contains.add("(");
        contains.add("processor1");
        contains.add("&");
        contains.add("processor2");
        contains.add(")");
        test(contains);
    }

    public static final String generateRule(List<String> allSymbols) {
        //后缀表达式
        String postfix = infixToPostfix(allSymbols);
        List<String> postFix = Arrays.asList(StringUtils.split(postfix, ","));
        //遍历并生成表达式
        String result = rawResult(postFix);
        return result;
    }

    public static final void test(List<String> contains) {
        String postfix = infixToPostfix(contains);
        System.out.println(postfix);
        List<String> postFix = Arrays.asList(StringUtils.split(postfix, ","));
        String result = rawResult(postFix);
        System.out.println(result);
//        System.out.println(result);
//        System.out.println("***************************");
    }

    private static final String[] UPPER_CASE_LETTER_ARR = new String[]{"A1", "B1", "C1", "D1", "E1", "F1"};

    public static String rawResult(List<String> postFix) {
        Stack<String> processes = new Stack<>();

        for (String ele : postFix) {
            if (",".equals(ele)) {
                continue;
            }
            if (isLetter(ele)) {
                processes.push(ele);
            } else {
                String rightExpression1 = processes.pop();
                String leftExpression1 = processes.pop();

                String[] rightList = rightExpression1.split(";");
                String[] leftList = leftExpression1.split(";");
                if (ConditionRelEnum.AND.getCode().equals(ele)) {
                    List<String> content = new ArrayList<>();
                    for (String leftExpression : leftList) {
                        //rawConents.add("(((A&B&C&D)&E) &F)");
                        for (String rightExpression : rightList) {
                            content.add(leftExpression + "->" + rightExpression);
//                            if (!leftExpression.contains("->") || !rightExpression.contains("->")) {//两端含有字符的话，那么就直接进行拼接
//
//                            }
                        }
                    }

//
//                    String UPPER_CASE_LETTER_ARR_ran = UPPER_CASE_LETTER_ARR[number1++];
//                    for (String leftItem : leftList) {
//                        finished.add(leftItem + "->" + UPPER_CASE_LETTER_ARR_ran);
//                    }
//                    for (String rightItem : rightList) {
//                        content.add(UPPER_CASE_LETTER_ARR_ran + "->" + rightItem);
//                    }
                    processes.push(StringUtils.join(content, ';'));
                } else {
                    List<String> content = new ArrayList<>();
                    List<String> letterGroup = new ArrayList<>();
                    for (String leftExpression : leftList) {
                        if (leftExpression.toCharArray().length == 1 && isLetter(leftExpression)) {
                            letterGroup.add(leftExpression);
                        } else {
                            content.add(leftExpression);
                        }
                    }
                    for (String rightExpression : rightList) {
                        if (rightExpression.toCharArray().length == 1 && isLetter(rightExpression)) {
                            letterGroup.add(rightExpression);
                        } else {
                            content.add(rightExpression);
                        }
                    }
                    if (!letterGroup.isEmpty()) {
                        content.add(StringUtils.join(letterGroup, ","));
                    }
                    processes.push(StringUtils.join(content, ';'));

//                    for (String leftExpression : leftList) {
//                        //rawConents.add("(((A&B&C&D)&E) &F)");
//                        for (String rightExpression : rightList) {
//                            content.add(leftExpression + "->" + rightExpression);
////                            if (!leftExpression.contains("->") || !rightExpression.contains("->")) {//两端含有字符的话，那么就直接进行拼接
////
////                            }
//                        }
//                    }
                }
            }
        }
        StringBuilder stringBuilder = new StringBuilder();
        for (String l : processes) {
            for (String m : l.split(";")) {
                stringBuilder.append(m + "->END;");
            }
        }
//        finished.addAll(processes);
//        return org.apache.commons.lang.StringUtils.join(processes, ".");
        return stringBuilder.toString();
    }

    private static boolean isList(String content) {
        return content != null && content.contains(";");
    }

    private static boolean isLetter(String letter) {
        return !(ConditionRelEnum.AND.getCode().equals(letter) || ConditionRelEnum.OR.getCode().equals(letter));
    }

    private static void test1() {
        Stack<Character> groupQueue = new Stack<>();
        groupQueue.add('c');
        groupQueue.add('d');
        Iterator<Character> characterIterator = groupQueue.iterator();

        while (characterIterator.hasNext()) {
            System.out.println(characterIterator.next());
        }
    }

    public static void main1(String rawContent) {


        Stack<Character> stack = new Stack<>();

        char[] charArr = rawContent.toCharArray();

        Boolean and = null;
        Boolean or = null;
        ArrayList<String> lines = new ArrayList<String>() {
        };
        for (Character character : charArr) {
            if (character.equals(')')) {
                if (!stack.isEmpty()) {
                    Queue<Character> groupQueue1 = new ConcurrentLinkedQueue<>();
                    while (!stack.isEmpty()) {
                        Character ele = stack.peek();
                        if (ele == '&') {
                            and = true;
                            or = null;
                            stack.pop();
                            continue;
                        }
                        if (ele == '|') {
                            or = true;
                            and = null;
                            stack.pop();
                            continue;
                        }

                        if (ele.equals('(')) {
                            stack.pop();
                            break;
                        }
                        groupQueue1.add(ele);
                        stack.pop();
                    }

                    List<Character> groupQueue = reverseQueue(groupQueue1);

                    if (lines.isEmpty()) {
                        if (and != null && and) {
                            String line = StringUtils.join(groupQueue, "->");
                            lines.add(line);
                            continue;
                        }
                        if (or != null && or) {
                            ArrayList<String> tempLines = new ArrayList<>(groupQueue.size());
                            for (Character groupChar : groupQueue) {
                                tempLines.add(new String(new char[]{groupChar}));
                            }
                            lines = tempLines;
                            continue;
                        }
                    } else {
                        if (and != null && and) {
                            ArrayList<String> tempLines = new ArrayList<String>() {
                            };
                            String andLine = StringUtils.join(groupQueue, "->");
                            for (String everyLine : lines) {
                                tempLines.add(everyLine + "->" + andLine);
                            }
                            lines = tempLines;
                            continue;
                        }
                        if (or != null && or) {
//                            ArrayList<String> tempLines = new ArrayList<>(lines.size() * groupQueue.size());
//                            for (String line : lines) {
//                                for (char groupEle : groupQueue) {
//                                    String groupTempLine = line + "->" + groupEle;
//                                    tempLines.add(groupTempLine);
//                                }
//                            }
//                            lines = tempLines;

                            for (char groupEle : groupQueue) {
                                lines.add(new String(new char[]{groupEle}));
                            }
                            continue;
                        }
                    }
                }
                continue;
            }
            stack.add(character);
        }

        System.out.println(StringUtils.join(lines, ';'));
    }

    private static List<Character> reverseQueue(Queue<Character> groupQueue1) {
        List<Character> result = new ArrayList<>(groupQueue1);
        Iterator<Character> iterator = groupQueue1.iterator();
        int i = groupQueue1.size() - 1;
        while (iterator.hasNext()) {
            result.set(i, iterator.next());
            i--;
        }
        return result;
    }


}
