package model;

public class Money {
  public static String format(long amount){
      long rupees = amount / 100;
      long paise = amount % 100;

      if(paise < 10){
          return "Rs. " + rupees + ".0" + paise;
      }

      return "Rs. " + rupees + "." + paise;
  }

    public static long parse(String amount) {

        amount = amount.trim();

        java.math.BigDecimal value = new java.math.BigDecimal(amount);

        return value.movePointRight(2).longValueExact();
    }

}
