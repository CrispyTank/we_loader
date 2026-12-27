package net.fabricmc.loader.api.metadata;

/**
 * 作者/贡献者信息。对应 Fabric Loader API
 * {@code net.fabricmc.loader.api.metadata.Person}。
 *
 * <p>自研兼容实现：姓名 + 可选联系方式；无联系方式时为 {@link ContactInformation#EMPTY}。</p>
 */
public final class Person {

    private final String name;
    private final ContactInformation contact;

    /**
     * @param name    姓名
     * @param contact 联系方式，null 记为空
     */
    public Person(String name, ContactInformation contact) {
        this.name = name == null ? "" : name;
        this.contact = contact == null ? ContactInformation.EMPTY : contact;
    }

    /**
     * @return 姓名
     */
    public String getName() {
        return name;
    }

    /**
     * @return 联系方式
     */
    public ContactInformation getContact() {
        return contact;
    }

    @Override
    public String toString() {
        return "Person{name=" + name + ", contact=" + contact + "}";
    }
}
