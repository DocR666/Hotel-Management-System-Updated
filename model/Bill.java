package model;

import java.time.LocalDate;

public class Bill {
    private int billId;
    private String guestName;
    private int roomNumber;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private double totalAmount;
    private String paymentStatus; // "PAID" or "UNPAID"

    public Bill(int billId, String guestName, int roomNumber,
                LocalDate checkIn, LocalDate checkOut,
                double totalAmount, String paymentStatus) {
        this.billId        = billId;
        this.guestName     = guestName;
        this.roomNumber    = roomNumber;
        this.checkIn       = checkIn;
        this.checkOut      = checkOut;
        this.totalAmount   = totalAmount;
        this.paymentStatus = paymentStatus;
    }

    public int       getBillId()        { return billId; }
    public String    getGuestName()     { return guestName; }
    public int       getRoomNumber()    { return roomNumber; }
    public LocalDate getCheckIn()       { return checkIn; }
    public LocalDate getCheckOut()      { return checkOut; }
    public double    getTotalAmount()   { return totalAmount; }
    public String    getPaymentStatus() { return paymentStatus; }
    public void      setPaymentStatus(String s) { paymentStatus = s; }

    public long getNights() {
        return java.time.temporal.ChronoUnit.DAYS.between(checkIn, checkOut);
    }
}